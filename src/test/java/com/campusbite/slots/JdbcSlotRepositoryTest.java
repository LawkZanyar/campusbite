package com.campusbite.slots;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * M6 Pickup Slots (owner: Hananeh).
 * Tests the SQL of JdbcSlotRepository against H2 with db/03_slots.sql and its seed
 * (12 slots today, 12 tomorrow). Every test is rolled back.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(JdbcSlotRepository.class)
class JdbcSlotRepositoryTest {

    @Autowired
    private JdbcSlotRepository repository;

    private final LocalDate today = LocalDate.now();

    @Test
    void seedHasTwelveSlotsTodayAndTomorrow() {
        List<PickupSlot> slots = repository.findByDate(today);

        assertThat(slots).hasSize(12);
        assertThat(slots.get(0).getLabel()).isEqualTo("11:00 - 11:15");
        assertThat(slots.get(0).getUsed()).isZero();
        assertThat(slots.get(0).getCapacity()).isEqualTo(20);
        assertThat(repository.findByDate(today.plusDays(1))).hasSize(12);
        assertThat(repository.findByDate(today.plusDays(5))).isEmpty();
    }

    @Test
    void existsSaveAndFind() {
        LocalDate day = today.plusDays(3);
        assertThat(repository.exists(day, LocalTime.of(12, 0))).isFalse();

        PickupSlot saved = repository.save(new PickupSlot(day, LocalTime.of(12, 0), LocalTime.of(12, 15), 5));

        assertThat(saved.getId()).isNotNull();
        assertThat(repository.exists(day, LocalTime.of(12, 0))).isTrue();
        assertThat(repository.findById(saved.getId()).get().getCapacity()).isEqualTo(5);
    }

    @Test
    void updateCapacityAndDelete() {
        Long id = repository.findByDate(today).get(0).getId();

        repository.updateCapacity(id, 3);
        assertThat(repository.findById(id).get().getRemaining()).isEqualTo(3);

        repository.delete(id);
        assertThat(repository.findById(id)).isEmpty();
    }

    @Test
    void countsAreZeroWithoutOrdersAndLockWorks() {
        Long id = repository.findByDate(today).get(0).getId();

        repository.lockSlot(id);        // must not fail; the real effect is tested in Week 12
        assertThat(repository.countActiveOrders(id)).isZero();
        assertThat(repository.countAllOrders(id)).isZero();
    }
}
