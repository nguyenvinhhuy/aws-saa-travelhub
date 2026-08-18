# RISK.md — Rủi ro đã biết khi dùng Lambda SnapStart (Java)

File này ghi lại 2 rủi ro thật của **AWS Lambda SnapStart** áp dụng cho
Lambda `order-processor` (Spring Boot + Java 25) ở Phase 4 — để tra cứu
nhanh khi debug thay vì phải nhớ lại/research lại từ đầu.

Cả 2 rủi ro đều xuất phát từ cùng 1 cơ chế: SnapStart **chụp snapshot**
JVM đã khởi tạo xong (sau khi Spring context load hết), rồi **tái sử
dụng snapshot đó** cho nhiều lần "cold start" sau — nghĩa là bất kỳ state
nào được tạo ra lúc khởi tạo (trước lúc chụp) đều có thể bị "đông cứng"
và dùng lại y hệt cho nhiều execution environment khác nhau.

Nguồn chính thức: [AWS Docs - Handling uniqueness with SnapStart](https://docs.aws.amazon.com/lambda/latest/dg/snapstart-uniqueness.html),
[AWS Docs - SnapStart runtime hooks for Java](https://docs.aws.amazon.com/lambda/latest/dg/snapstart-runtime-hooks-java.html)

---

## Rủi ro #1 — Uniqueness / SecureRandom bị trùng lặp

**Vấn đề:** nếu random seed (`SecureRandom`, UUID, token...) được tạo lúc
khởi tạo bean/class-level field — TRƯỚC khi snapshot được chụp — thì
nhiều Lambda execution environment "rã đông" từ cùng 1 snapshot có thể
**sinh ra cùng 1 chuỗi ngẫu nhiên**, vì chúng cùng bắt đầu từ đúng 1 trạng
thái RNG đã snapshot.

**Áp dụng cho code hiện tại:** **CHƯA áp dụng** —
[OrderProcessorApplication.java](lambda_src/src/main/java/com/travelhub/orderprocessor/OrderProcessorApplication.java)
hiện không sinh random/token/UUID gì cả (chỉ đọc SQS, publish SNS).

**Sẽ áp dụng khi nào:** ngay khi thêm logic **sinh mã đặt chỗ/mã vé
unique** (rất có thể sẽ cần cho app đặt tour) vào 1 Lambda có bật
SnapStart. Nếu quên xử lý, triệu chứng là: **2 booking khác nhau, ở 2
container Lambda khác nhau, ra cùng 1 mã** — lỗi rất khó tái hiện khi test
local (chỉ chạy 1 container), chỉ lộ ra khi có traffic thật với nhiều cold
start song song.

**Cách sửa — dùng CRaC `afterRestore` hook để reseed:**

Thêm dependency vào `pom.xml`:
```xml
<dependency>
  <groupId>org.crac</groupId>
  <artifactId>crac</artifactId>
</dependency>
```

Code mẫu — reseed `SecureRandom` ngay sau khi resume, KHÔNG cache seed cũ:
```java
import org.crac.Core;
import org.crac.Resource;
import java.security.SecureRandom;

public class BookingCodeGenerator implements Resource {
    private SecureRandom random;

    public BookingCodeGenerator() {
        random = new SecureRandom();
        Core.getGlobalContext().register(this);
    }

    @Override
    public void beforeCheckpoint(org.crac.Context<? extends Resource> context) {
        // không cần làm gì đặc biệt trước khi chụp
    }

    @Override
    public void afterRestore(org.crac.Context<? extends Resource> context) {
        // BẮT BUỘC: tạo lại SecureRandom mới sau resume, không dùng lại
        // instance đã có trong snapshot.
        random = new SecureRandom();
    }

    public String generateBookingCode() {
        return Long.toHexString(random.nextLong());
    }
}
```

AWS còn cung cấp **SpotBugs plugin** quét code Java tự động phát hiện chỗ
vi phạm assumption này — chạy như 1 bước trong CI trước khi build jar.

---

## Rủi ro #2 — Kết nối bị "đóng băng" (frozen connection)

**Vấn đề:** state của bất kỳ connection nào mở lúc khởi tạo (DB, HTTP
client, AWS SDK client...) **không được đảm bảo còn sống** sau khi
resume từ snapshot — có thể đã vài tiếng hoặc vài ngày sau, network/socket
cũ đã chết.

**Áp dụng cho code hiện tại:** **CÓ, ngay bây giờ** — xem
[OrderProcessorApplication.java:26](lambda_src/src/main/java/com/travelhub/orderprocessor/OrderProcessorApplication.java#L26):

```java
SnsClient sns = SnsClient.create();
```

Dòng này chạy lúc Spring bean khởi tạo (trước snapshot). Triệu chứng nếu
gặp lỗi thật: request **đầu tiên** sau khi 1 snapshot được resume (sau
thời gian dài không có traffic) bị lỗi kiểu `connection reset`,
`SdkClientException`, hoặc timeout — nhưng các request sau đó lại chạy
bình thường (vì lúc đó SDK đã tự tạo lại connection mới).

**Cách sửa — dùng CRaC hook để đóng/mở lại client quanh thời điểm
snapshot:**

```java
import org.crac.Core;
import org.crac.Resource;
import software.amazon.awssdk.services.sns.SnsClient;

public class SnsClientHolder implements Resource {
    private SnsClient client;

    public SnsClientHolder() {
        client = SnsClient.create();
        Core.getGlobalContext().register(this);
    }

    @Override
    public void beforeCheckpoint(org.crac.Context<? extends Resource> context) {
        client.close(); // đóng connection cũ trước khi chụp snapshot
    }

    @Override
    public void afterRestore(org.crac.Context<? extends Resource> context) {
        client = SnsClient.create(); // mở lại connection MỚI sau resume
    }

    public SnsClient get() {
        return client;
    }
}
```

**Ưu tiên áp dụng khi nào:** function hiện tại (SQS→SNS, traffic thấp,
chạy async) rủi ro thực tế **thấp** — nhưng **bắt buộc phải làm đúng cách
này** nếu sau này Lambda kết nối trực tiếp RDS (mở `Connection` JDBC lúc
khởi tạo) hoặc giữ 1 token lấy từ Secrets Manager lúc init, vì DB
connection/token hết hạn nhạy cảm hơn nhiều so với SNS client.

---

## Checklist debug nhanh (khi gặp lỗi lạ, không tái hiện được ở local)

- [ ] Lỗi chỉ xảy ra ở **request đầu tiên sau 1 khoảng im lặng dài**, các
      request sau bình thường? → nghi rủi ro #2 (frozen connection).
- [ ] 2 bản ghi khác nhau (booking, token, session id...) **trùng giá
      trị** dù logic sinh ra chúng dùng random/UUID? → nghi rủi ro #1
      (uniqueness).
- [ ] Cả 2 đều liên quan tới **code chạy lúc class/bean khởi tạo** (static
      field, constructor, `@Bean` method) — không liên quan tới logic bên
      trong hàm xử lý request.
- [ ] Fix chung: chuyển phần khởi tạo "nhạy cảm" (random, connection) vào
      CRaC `afterRestore` hook thay vì để ở constructor/static init.
