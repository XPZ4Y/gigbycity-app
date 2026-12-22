/*
Purpose: Wrap the canonical /api/tickets/my-tickets endpoint.
Classes: TicketService.
*/
package com.gigbycity.app.net;

public final class TicketService {
    private TicketService() {
    }

    public static ApiResult getMyTickets(String token) {
        return ApiClient.get("/api/tickets/my-tickets", token);
    }
}
