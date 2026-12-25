package com.example.dantruventu.DTO.Request.warehouse;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

public final class AdminSerialMaintenanceRequest {
  private AdminSerialMaintenanceRequest() {}

  @Getter
  @Setter
  public static class Cancel {
    @JsonProperty("so_serial_hien_tai")
    @NotBlank
    @Size(max = 100)
    private String soSerialHienTai;

    @JsonProperty("ly_do")
    @NotBlank
    @Size(max = 150)
    private String lyDo;

    @JsonAnySetter
    public void rejectUnknownField(String name, JsonNode value) {
      throw new IllegalArgumentException("Trường không được hỗ trợ: " + name);
    }
  }

  @Getter
  @Setter
  public static class Rename extends Cancel {
    @JsonProperty("so_serial_moi")
    @NotBlank
    @Size(max = 100)
    private String soSerialMoi;
  }
}
