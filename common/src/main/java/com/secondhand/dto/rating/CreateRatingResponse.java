package com.secondhand.dto.rating;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateRatingResponse {
    private Integer ratingId;
    private Byte rating;
    private String comment;
}
