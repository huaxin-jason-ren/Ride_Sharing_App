package com.unimelb.swen90007.reactexampleapi.model;

public class Driver extends User {

    //for new registration
    public Driver(String name,String email,String passwordHash) {
        super(name,email,passwordHash,Role.DRIVER);

    }
    // load from database （have id）
    public Driver(int id, String name,String email,String passwordHash) {
        super(id,name,email,passwordHash,Role.DRIVER);
    }



}
