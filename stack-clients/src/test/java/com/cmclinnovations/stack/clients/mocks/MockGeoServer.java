package com.cmclinnovations.stack.clients.mocks;

import com.cmclinnovations.stack.clients.core.RESTEndpointConfig;
import com.cmclinnovations.stack.clients.geoserver.GeoServerClient;

public class MockGeoServer extends MockHTTPService {

    public MockGeoServer() {
        GeoServerClient.writeEndpointConfig(
                new RESTEndpointConfig("geoserver", url,
                        "user", null));
    }

}
