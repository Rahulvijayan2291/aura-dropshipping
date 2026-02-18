package com.aura.dropshipping.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContactInfo {
    private String primaryContact;
    private String email;
    private String phone;
    private String alternatePhone;
    private String fax;
    private String supportEmail;
    private String supportPhone;
    private String emergencyContact;
    private String emergencyPhone;
}