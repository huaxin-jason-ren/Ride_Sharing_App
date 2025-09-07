package com.unimelb.swen90007.reactexampleapi.model;

public class UserDto {
    public int id;
    public String name;
    public String email;
    public String role;

    public static UserDto from(User u) {
        UserDto dto = new UserDto();
        dto.id = u.getId();
        dto.name = u.getName();
        dto.email = u.getEmail();
        dto.role = u.getRole().name();
        return dto;
    }
}
