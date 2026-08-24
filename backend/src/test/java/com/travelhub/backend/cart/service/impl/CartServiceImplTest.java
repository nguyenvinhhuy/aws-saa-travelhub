package com.travelhub.backend.cart.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.travelhub.backend.booking.domain.BookingStatus;
import com.travelhub.backend.booking.dto.request.CreateBookingRequest;
import com.travelhub.backend.booking.dto.response.BookingResponse;
import com.travelhub.backend.booking.service.BookingService;
import com.travelhub.backend.cart.domain.CartItem;
import com.travelhub.backend.cart.domain.CartSession;
import com.travelhub.backend.cart.dto.request.AddCartItemRequest;
import com.travelhub.backend.cart.dto.response.CartResponse;
import com.travelhub.backend.cart.mapper.CartMapper;
import com.travelhub.backend.cart.repository.CartRepository;
import com.travelhub.backend.common.exception.BadRequestException;
import com.travelhub.backend.tour.domain.Tour;
import com.travelhub.backend.tour.service.TourService;

@ExtendWith(MockitoExtension.class)
class CartServiceImplTest {

    @Mock
    private CartRepository cartRepository;
    @Mock
    private CartMapper cartMapper;
    @Mock
    private TourService tourService;
    @Mock
    private BookingService bookingService;

    private CartServiceImpl cartService;

    @BeforeEach
    void setUp() {
        cartService = new CartServiceImpl(cartRepository, cartMapper, tourService, bookingService);
    }

    private Tour buildTour(Long id, BigDecimal price) {
        Tour tour = new Tour();
        tour.setId(id);
        tour.setPrice(price);
        return tour;
    }

    @Test
    void getCart_noExistingCart_returnsEmptyCartResponse() {
        when(cartRepository.findBySessionId("1")).thenReturn(null);
        CartResponse response = new CartResponse("1", List.of());
        when(cartMapper.toResponse(any(CartSession.class))).thenReturn(response);

        assertThat(cartService.getCart(1L)).isEqualTo(response);
    }

    @Test
    void addItem_newTour_addsItemAndSavesWithFreshTtl() {
        when(cartRepository.findBySessionId("1")).thenReturn(null);
        Tour tour = buildTour(10L, BigDecimal.valueOf(100));
        when(tourService.getTourEntityOrThrow(10L)).thenReturn(tour);
        when(cartRepository.save(any(CartSession.class))).thenAnswer(inv -> inv.getArgument(0));
        CartResponse response = new CartResponse("1", List.of());
        when(cartMapper.toResponse(any(CartSession.class))).thenReturn(response);

        cartService.addItem(1L, new AddCartItemRequest(10L, 2));

        ArgumentCaptor<CartSession> captor = ArgumentCaptor.forClass(CartSession.class);
        verify(cartRepository).save(captor.capture());
        CartSession saved = captor.getValue();
        assertThat(saved.getItems()).hasSize(1);
        assertThat(saved.getItems().get(0).getTourId()).isEqualTo(10L);
        assertThat(saved.getItems().get(0).getQuantity()).isEqualTo(2);
        assertThat(saved.getItems().get(0).getUnitPrice()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(saved.getExpiresAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void addItem_tourAlreadyInCart_mergesQuantityInsteadOfDuplicating() {
        CartSession existingCart = new CartSession();
        existingCart.setSessionId("1");
        CartItem existingItem = new CartItem();
        existingItem.setTourId(10L);
        existingItem.setQuantity(1);
        existingItem.setUnitPrice(BigDecimal.valueOf(100));
        existingCart.setItems(new ArrayList<>(List.of(existingItem)));
        when(cartRepository.findBySessionId("1")).thenReturn(existingCart);
        Tour tour = buildTour(10L, BigDecimal.valueOf(100));
        when(tourService.getTourEntityOrThrow(10L)).thenReturn(tour);
        when(cartRepository.save(any(CartSession.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cartMapper.toResponse(any(CartSession.class))).thenReturn(new CartResponse("1", List.of()));

        cartService.addItem(1L, new AddCartItemRequest(10L, 3));

        ArgumentCaptor<CartSession> captor = ArgumentCaptor.forClass(CartSession.class);
        verify(cartRepository).save(captor.capture());
        assertThat(captor.getValue().getItems()).hasSize(1);
        assertThat(captor.getValue().getItems().get(0).getQuantity()).isEqualTo(4);
    }

    @Test
    void removeItem_removesMatchingTour() {
        CartSession existingCart = new CartSession();
        existingCart.setSessionId("1");
        CartItem item1 = new CartItem();
        item1.setTourId(10L);
        CartItem item2 = new CartItem();
        item2.setTourId(20L);
        existingCart.setItems(new ArrayList<>(List.of(item1, item2)));
        when(cartRepository.findBySessionId("1")).thenReturn(existingCart);
        when(cartRepository.save(any(CartSession.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cartMapper.toResponse(any(CartSession.class))).thenReturn(new CartResponse("1", List.of()));

        cartService.removeItem(1L, 10L);

        ArgumentCaptor<CartSession> captor = ArgumentCaptor.forClass(CartSession.class);
        verify(cartRepository).save(captor.capture());
        assertThat(captor.getValue().getItems()).extracting(CartItem::getTourId).containsExactly(20L);
    }

    @Test
    void clearCart_deletesBySessionId() {
        cartService.clearCart(1L);

        verify(cartRepository).deleteBySessionId("1");
    }

    @Test
    void checkout_emptyCart_throwsBadRequest() {
        when(cartRepository.findBySessionId("1")).thenReturn(null);

        assertThatThrownBy(() -> cartService.checkout(1L)).isInstanceOf(BadRequestException.class);

        verify(bookingService, never()).createBooking(any(), any());
        verify(cartRepository, never()).deleteBySessionId(any());
    }

    @Test
    void checkout_nonEmptyCart_createsBookingPerItemThenClearsCart() {
        CartSession cart = new CartSession();
        cart.setSessionId("1");
        CartItem item1 = new CartItem();
        item1.setTourId(10L);
        item1.setQuantity(2);
        CartItem item2 = new CartItem();
        item2.setTourId(20L);
        item2.setQuantity(1);
        cart.setItems(new ArrayList<>(List.of(item1, item2)));
        when(cartRepository.findBySessionId("1")).thenReturn(cart);

        BookingResponse response1 = new BookingResponse(1L, 1L, 10L, "Tour A", 2, BigDecimal.valueOf(200),
                BookingStatus.PENDING, null);
        BookingResponse response2 = new BookingResponse(2L, 1L, 20L, "Tour B", 1, BigDecimal.valueOf(50),
                BookingStatus.PENDING, null);
        when(bookingService.createBooking(1L, new CreateBookingRequest(10L, 2))).thenReturn(response1);
        when(bookingService.createBooking(1L, new CreateBookingRequest(20L, 1))).thenReturn(response2);

        List<BookingResponse> result = cartService.checkout(1L);

        assertThat(result).containsExactly(response1, response2);
        verify(cartRepository).deleteBySessionId("1");
    }
}
