package com.campusbite.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.campusbite.auth.SessionUser;
import com.campusbite.checkout.JdbcOrderRepository;
import com.campusbite.checkout.Order;
import com.campusbite.checkout.OrderItem;
import com.campusbite.checkout.OrderStatus;
import com.campusbite.common.BusinessException;
import com.campusbite.common.NotFoundException;
import com.campusbite.slots.JdbcSlotRepository;
import com.campusbite.users.Role;

/**
 * M3 Menu Catalogue (owner: Pasha).
 * Review rules (business rule 8) on H2. In @BeforeEach the demo student (user 1) gets a
 * COLLECTED order with Baklava (item 14), made with Hananeh's JdbcOrderRepository.
 * Every test is rolled back.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({ReviewRepository.class, ReviewService.class, JdbcOrderRepository.class, JdbcSlotRepository.class})
class ReviewServiceTest {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private JdbcOrderRepository orders;

    @Autowired
    private JdbcSlotRepository slots;

    private final SessionUser student = new SessionUser(1L, "Demo Student", "student@campusbite.test", Role.STUDENT);
    private final SessionUser kitchen = new SessionUser(2L, "Demo Kitchen", "kitchen@campusbite.test", Role.KITCHEN);

    @BeforeEach
    void studentCollectedBaklava() {
        Order order = new Order();
        order.setUserId(1L);
        order.setSlotId(slots.findByDate(LocalDate.now()).get(0).getId());
        order.setStatus(OrderStatus.COLLECTED);
        order.setPickupCode("RVW234");
        order.setCreatedAt(LocalDateTime.now());
        order.getItems().add(new OrderItem(14L, "Baklava (3 pieces)", 1, 2000));
        order.setTotalIqd(2000);
        orders.save(order);
    }

    private ReviewForm form(int rating, String comment) {
        ReviewForm form = new ReviewForm();
        form.setRating(rating);
        form.setComment(comment);
        return form;
    }

    @Test
    void onlyAStudentWhoCollectedTheItemCanReview() {
        assertThat(reviewService.canReview(student, 14L)).isTrue();
        assertThat(reviewService.canReview(student, 1L)).isFalse();      // never ordered biryani
        assertThat(reviewService.canReview(kitchen, 14L)).isFalse();     // staff don't review
        assertThat(reviewService.canReview(null, 14L)).isFalse();        // not logged in
        assertThatThrownBy(() -> reviewService.saveReview(student, 1L, form(5, "Great")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void savingTwiceUpdatesTheSameReview() {
        reviewService.saveReview(student, 14L, form(3, "OK"));
        reviewService.saveReview(student, 14L, form(5, "  Actually great  "));

        ItemReviews page = reviewService.getItemReviews(14L, student);
        assertThat(page.getReviews()).hasSize(1);
        assertThat(page.getReviews().get(0).getRating()).isEqualTo(5);
        assertThat(page.getReviews().get(0).getComment()).isEqualTo("Actually great");
        assertThat(page.getReviews().get(0).getUserName()).isEqualTo("Demo Student");
        assertThat(page.isHasMyReview()).isTrue();
        assertThat(page.getSummary().getLabel()).isEqualTo("5.0 / 5 (1 review)");
    }

    @Test
    void noReviewsYet() {
        assertThat(reviewService.getItemReviews(14L, null).getSummary().getLabel()).isEqualTo("No reviews yet");
    }

    @Test
    void deleteOnlyMyOwnReview() {
        reviewService.saveReview(student, 14L, form(4, null));
        Long reviewId = reviewService.findMyReviews(1L).get(0).getId();

        assertThatThrownBy(() -> reviewService.deleteReview(2L, reviewId))     // somebody else
                .isInstanceOf(NotFoundException.class);
        reviewService.deleteReview(1L, reviewId);
        assertThat(reviewService.findMyReviews(1L)).isEmpty();
    }
}
