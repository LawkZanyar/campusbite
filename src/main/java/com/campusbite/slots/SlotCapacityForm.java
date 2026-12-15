package com.campusbite.slots;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * M6 Pickup Slots (owner: Hananeh).
 * The "edit slot" form: only the capacity can be changed (times stay fixed).
 */
public class SlotCapacityForm {

    @NotNull(message = "Please enter a capacity")
    @Min(value = 1, message = "Capacity must be at least 1")
    @Max(value = 100, message = "Capacity can be at most 100")
    private Integer capacity;

    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
}
