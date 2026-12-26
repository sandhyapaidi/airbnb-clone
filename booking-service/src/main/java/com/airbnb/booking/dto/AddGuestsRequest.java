package com.airbnb.booking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AddGuestsRequest {

  @NotEmpty private List<@Valid GuestRequest> guests;
}
