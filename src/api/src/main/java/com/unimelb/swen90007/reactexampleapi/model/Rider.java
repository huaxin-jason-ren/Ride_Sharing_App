package com.unimelb.swen90007.reactexampleapi.model;

public class Rider extends  User{


    //for new registration
    public Rider(String name, String email, String passwordHash) {
        super(name, email, passwordHash,Role.RIDER);
    }
    // load from database （have id）
    public Rider(int id, String name, String email, String passwordHash) {
        super(id, name, email,passwordHash, Role.RIDER);
    }







}
