package com.example.demo.service;

import com.example.demo.model.Flight;
import com.example.demo.model.FlightSearchResponse;
import com.example.demo.model.Layover;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class FlightService {

    @Value("${serpapi.api.key:}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();

    private static final String SERPAPI_BASE_URL = "https://serpapi.com/search.json";

    public FlightSearchResponse searchFlights(String departureId, String arrivalId,
                                               String outboundDate, String returnDate,
                                               Integer adults, String travelClass,
                                               String type) {
        if (apiKey == null || apiKey.isEmpty()) {
            FlightSearchResponse errorResponse = new FlightSearchResponse();
            errorResponse.setError("SerpAPI key not configured. Set 'serpapi.api.key' in application.properties.");
            return errorResponse;
        }

        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(SERPAPI_BASE_URL)
                .queryParam("engine", "google_flights")
                .queryParam("departure_id", departureId)
                .queryParam("arrival_id", arrivalId)
                .queryParam("outbound_date", outboundDate)
                .queryParam("api_key", apiKey);

        if (returnDate != null && !returnDate.isEmpty()) {
            builder.queryParam("return_date", returnDate);
        }
        if (adults != null) {
            builder.queryParam("adults", adults);
        }
        if (travelClass != null && !travelClass.isEmpty()) {
            builder.queryParam("travel_class", mapTravelClass(travelClass));
        }
        if (type != null && !type.isEmpty()) {
            builder.queryParam("type", mapTripType(type));
        }

        String url = builder.toUriString();

        try {
            Map<String, Object> result = restTemplate.getForObject(url, Map.class);
            return parseResponse(result, departureId, arrivalId, outboundDate, returnDate);
        } catch (Exception e) {
            FlightSearchResponse errorResponse = new FlightSearchResponse();
            errorResponse.setError("Failed to fetch flights: " + e.getMessage());
            return errorResponse;
        }
    }

    private FlightSearchResponse parseResponse(Map<String, Object> result,
                                                String departureId, String arrivalId,
                                                String outboundDate, String returnDate) {
        FlightSearchResponse response = new FlightSearchResponse();
        response.setDepartureAirport(departureId);
        response.setArrivalAirport(arrivalId);
        response.setDepartureDate(outboundDate);
        response.setReturnDate(returnDate);

        List<Flight> flights = new ArrayList<>();

        // Parse "best_flights" from SerpAPI response
        List<Map<String, Object>> bestFlights = (List<Map<String, Object>>) result.get("best_flights");
        if (bestFlights != null) {
            for (Map<String, Object> flightGroup : bestFlights) {
                Flight flight = parseFlightGroup(flightGroup);
                if (flight != null) {
                    flights.add(flight);
                }
            }
        }

        // Parse "other_flights" from SerpAPI response
        List<Map<String, Object>> otherFlights = (List<Map<String, Object>>) result.get("other_flights");
        if (otherFlights != null) {
            for (Map<String, Object> flightGroup : otherFlights) {
                Flight flight = parseFlightGroup(flightGroup);
                if (flight != null) {
                    flights.add(flight);
                }
            }
        }

        response.setFlights(flights);
        response.setTotalResults(flights.size());
        return response;
    }

    private Flight parseFlightGroup(Map<String, Object> flightGroup) {
        Flight flight = new Flight();

        List<Map<String, Object>> flightLegs = (List<Map<String, Object>>) flightGroup.get("flights");
        if (flightLegs == null || flightLegs.isEmpty()) {
            return null;
        }

        // Use the first leg for primary flight info
        Map<String, Object> firstLeg = flightLegs.get(0);
        flight.setAirline((String) firstLeg.get("airline"));
        flight.setFlightNumber((String) firstLeg.get("flight_number"));

        Map<String, Object> departureAirport = (Map<String, Object>) firstLeg.get("departure_airport");
        if (departureAirport != null) {
            flight.setDepartureAirport((String) departureAirport.get("id"));
            flight.setDepartureTime((String) departureAirport.get("time"));
        }

        // Use the last leg for arrival info
        Map<String, Object> lastLeg = flightLegs.get(flightLegs.size() - 1);
        Map<String, Object> arrivalAirport = (Map<String, Object>) lastLeg.get("arrival_airport");
        if (arrivalAirport != null) {
            flight.setArrivalAirport((String) arrivalAirport.get("id"));
            flight.setArrivalTime((String) arrivalAirport.get("time"));
        }

        // Total duration
        Object totalDuration = flightGroup.get("total_duration");
        if (totalDuration != null) {
            int minutes = ((Number) totalDuration).intValue();
            flight.setDuration(minutes / 60 + "h " + minutes % 60 + "m");
        }

        // Stops
        flight.setStops(flightLegs.size() - 1);

        // Price
        Object price = flightGroup.get("price");
        if (price != null) {
            flight.setPrice("$" + price);
        }

        // Travel class
        flight.setTravelClass((String) firstLeg.get("travel_class"));

        // Layovers
        List<Map<String, Object>> layoverData = (List<Map<String, Object>>) flightGroup.get("layovers");
        if (layoverData != null) {
            List<Layover> layovers = new ArrayList<>();
            for (Map<String, Object> l : layoverData) {
                Layover layover = new Layover();
                layover.setAirport((String) l.get("name"));
                Object layoverDuration = l.get("duration");
                if (layoverDuration != null) {
                    int min = ((Number) layoverDuration).intValue();
                    layover.setDuration(min / 60 + "h " + min % 60 + "m");
                }
                layovers.add(layover);
            }
            flight.setLayovers(layovers);
        }

        return flight;
    }

    private int mapTravelClass(String travelClass) {
        switch (travelClass.toLowerCase()) {
            case "business":
                return 2;
            case "first":
                return 3;
            case "premium_economy":
                return 4;
            default:
                return 1; // economy
        }
    }

    private int mapTripType(String type) {
        switch (type.toLowerCase()) {
            case "one_way":
                return 2;
            case "multi_city":
                return 3;
            default:
                return 1; // round trip
        }
    }
}
