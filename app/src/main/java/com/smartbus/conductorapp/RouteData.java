package com.smartbus.conductorapp;

import java.util.ArrayList;
import java.util.HashMap;

public class RouteData {
    public static HashMap<String, ArrayList<String>> getRoutes() {
        HashMap<String, ArrayList<String>> routes = new HashMap<>();

        // Route 1
        ArrayList<String> route1 = new ArrayList<>();
        route1.add("Pune");
        route1.add("Nasik Phata");
        route1.add("Bhosari");
        route1.add("Chakan");
        route1.add("Rajgurunagar");
        route1.add("Alephata");
        route1.add("Sangamner");
        routes.put("Pune - Sangamner", route1);

        // Route 2
        ArrayList<String> route2 = new ArrayList<>();
        route2.add("Pune ");
        route2.add("Lonavala");
        route2.add("Vashi");
        route2.add("Mumbai");
        routes.put("Pune - Mumbai", route2);

        // Route 3
        ArrayList<String> route3 = new ArrayList<>();
        route3.add("Pune ");
        route3.add("Shikrapur");
        route3.add("Shirur");
        route3.add("Ahilyanagar");
        routes.put("Pune - Ahilyanagar", route3);
        return routes;
    }
}