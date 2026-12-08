package com.cmclinnovations.stack.clients.mocks;

import java.net.MalformedURLException;
import java.net.URISyntaxException;

import com.cmclinnovations.stack.clients.core.RESTEndpointConfig;
import com.cmclinnovations.stack.clients.geoserver.GeoServerClient;

public class MockGeoServer extends MockHTTPService {

    public MockGeoServer() throws MalformedURLException, URISyntaxException {
        GeoServerClient.writeEndpointConfig(
                new RESTEndpointConfig("geoserver", url,
                        "user", null));
    }

}
