package com.example.demo.controller;

import com.example.demo.model.FlightSearchResponse;
import com.example.demo.service.FlightService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/flights")
public class FlightController {

    @Autowired
    private FlightService flightService;

    /**
     * Search for flights using Google Flights via SerpAPI.
     *
     * @param departureId  Departure airport code (e.g., "JFK")
     * @param arrivalId    Arrival airport code (e.g., "LAX")
     * @param outboundDate Outbound date in YYYY-MM-DD format
     * @param returnDate   Return date in YYYY-MM-DD format (optional for one-way)
     * @param adults       Number of adult passengers (default 1)
     * @param travelClass  Travel class: economy, business, first, premium_economy
     * @param type         Trip type: round_trip, one_way, multi_city
     * @return FlightSearchResponse with matching flights
     */
    @GetMapping("/search")
    public FlightSearchResponse searchFlights(
            @RequestParam(value = "departure_id") String departureId,
            @RequestParam(value = "arrival_id") String arrivalId,
            @RequestParam(value = "outbound_date") String outboundDate,
            @RequestParam(value = "return_date", required = false) String returnDate,
            @RequestParam(value = "adults", required = false, defaultValue = "1") Integer adults,
            @RequestParam(value = "travel_class", required = false, defaultValue = "economy") String travelClass,
            @RequestParam(value = "type", required = false, defaultValue = "round_trip") String type) {

        return flightService.searchFlights(departureId, arrivalId, outboundDate,
                returnDate, adults, travelClass, type);
    }
}
