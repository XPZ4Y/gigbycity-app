/*
Purpose: Represent one ticket pricing tier for an event.
Classes: TicketTier.
*/
package com.gigbycity.app.model;

public class TicketTier {
    public String name = "";
    public double price = 0.0;

    public TicketTier() {
    }

    public TicketTier(String name, double price) {
        this.name = name;
        this.price = price;
    }
}
