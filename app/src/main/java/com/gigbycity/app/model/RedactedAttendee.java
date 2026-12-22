/*
Purpose: Represent a redacted attendee entry inside an event document.
Never stores ticketId, paymentId, or orderId.
Classes: RedactedAttendee.
*/
package com.gigbycity.app.model;

public class RedactedAttendee {
    public String userId = "";
    public String name = "";
    public String status = "paid";
    public String tierName = "";
    public String joinedAt = "";
}
