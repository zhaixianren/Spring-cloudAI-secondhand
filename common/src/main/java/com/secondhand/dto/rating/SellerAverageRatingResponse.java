package com.secondhand.dto.rating;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SellerAverageRatingResponse {
    private Double averageRating;
    private String creditLevel;
}
