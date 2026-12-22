/*
Purpose: Represent a canonical user ticket returned by GET /api/tickets/my-tickets.
Classes: MyTicket.
*/
package com.gigbycity.app.model;

public class MyTicket {
    public String ticketId = "";
    public String eventId = "";
    public String status = "paid";
    public String tierName = "";
    public double unitPrice = 0.0;
    public String joinedAt = "";
    public String eventTitle = "";
    public String eventDate = "";
    public String eventTime = "";
    public String eventLocation = "";
    public String eventImage = "";

    public boolean isCheckedIn() {
        return "checked-in".equalsIgnoreCase(status);
    }

    public String qrPayload() {
        return eventId + "-" + ticketId;
    }
}
