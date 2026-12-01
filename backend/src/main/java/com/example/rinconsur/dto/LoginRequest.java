package com.example.rinconsur.dto;

import lombok.Data;

@Data
public class LoginRequest {
    private String correo;
    private String password;
}