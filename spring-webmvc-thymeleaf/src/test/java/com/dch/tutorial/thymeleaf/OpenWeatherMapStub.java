package com.dch.tutorial.thymeleaf;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Stands in for OpenWeatherMap: answers every city with a fixed weather, except "Nowhere" which gets a 404, and
 * remembers the queries it got.
 */
final class OpenWeatherMapStub {

    static final String BODY = """
            {"coord":{"lon":107.6186,"lat":-6.9039},
             "weather":[{"id":500,"main":"Rain","description":"light rain","icon":"10d"}],
             "base":"stations",
             "main":{"temp":300.15,"pressure":1010,"humidity":80,"temp_min":298.15,"temp_max":302.15},
             "visibility":10000,
             "wind":{"speed":3.6,"deg":200},
             "clouds":{"all":75},
             "dt":1500000000,
             "sys":{"type":1,"id":8000,"message":0.0,"country":"ID","sunrise":1500000000,"sunset":1500040000},
             "id":1650357,"name":"Bandung","cod":200}
            """;

    private static OpenWeatherMapStub instance;

    private final HttpServer server;
    private final List<String> queries = new CopyOnWriteArrayList<>();

    private OpenWeatherMapStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/data/2.5/weather", exchange -> {
            String query = exchange.getRequestURI().getRawQuery();
            queries.add(URLDecoder.decode(query, StandardCharsets.UTF_8));
            boolean missing = query.contains("Nowhere");
            byte[] body = (missing ? "{\"cod\":\"404\"}" : BODY).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(missing ? 404 : 200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.setExecutor(runnable -> {
            Thread thread = new Thread(runnable);
            thread.setDaemon(true);
            thread.start();
        });
        server.start();
    }

    static synchronized OpenWeatherMapStub get() {
        if (instance == null) {
            try {
                instance = new OpenWeatherMapStub();
            } catch (IOException ex) {
                throw new IllegalStateException(ex);
            }
        }
        return instance;
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/data/2.5/weather";
    }

    List<String> queries() {
        return queries;
    }
}
