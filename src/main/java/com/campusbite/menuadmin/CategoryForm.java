package com.campusbite.menuadmin;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * M4 Menu & Stock Management (owner: Pasha).
 * Add / rename a category: its name and its position on the menu (sort order).
 */
public class CategoryForm {

    @NotBlank(message = "Please enter a category name")
    @Size(max = 60, message = "Category name can be at most 60 characters")
    private String name;

    @NotNull(message = "Please enter a sort order")
    @Min(value = 0, message = "Sort order must be 0 or more")
    @Max(value = 99, message = "Sort order can be at most 99")
    private Integer sortOrder = 0;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
