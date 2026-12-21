package com.github.dockerjava.jaxrs;

import java.net.URI;
import java.nio.file.Path;

import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.glassfish.jersey.CommonProperties;
import org.glassfish.jersey.apache5.connector.Apache5ClientProperties;
import org.glassfish.jersey.apache5.connector.Apache5ConnectorProvider;
import org.glassfish.jersey.client.ClientConfig;

import io.theworldavatar.swagger.podman.ApiClient;
import jakarta.ws.rs.client.Client;

final public class ApiClientExtension extends ApiClient {

    private final PoolingHttpClientConnectionManager connManager;
    private final URI dockerHost;

    public ApiClientExtension(URI dockerHost) {
        this.connManager = PoolingHttpClientConnectionManagerBuilder.create().build();
        this.dockerHost = dockerHost;

        httpClient = super.buildHttpClient(debugging);
    }

    @Override
    protected Client buildHttpClient(boolean debugging) {
        return null;
    }

    @Override
    protected void performAdditionalClientConfiguration(ClientConfig clientConfig) {
        clientConfig.connectorProvider(new Apache5ConnectorProvider());
        clientConfig.property(CommonProperties.FEATURE_AUTO_DISCOVERY_DISABLE, true);

        clientConfig.register(new ResponseStatusExceptionFilter());

        RequestConfig.Builder requestConfigBuilder = RequestConfig.custom();

        switch (dockerHost.getScheme()) {
            case "unix":
                // HttpClient 5 connects to the Unix domain socket directly, whatever host
                // the request URI names
                requestConfigBuilder.setUnixDomainSocket(Path.of(dockerHost.getPath()));
                break;
            default:
                throw new IllegalArgumentException("Unsupported protocol scheme: " + dockerHost);
        }

        clientConfig.property(Apache5ClientProperties.CONNECTION_MANAGER, connManager);
        // Stop Jersey closing the pool when its ClientRuntime is closed or garbage
        // collected
        clientConfig.property(Apache5ClientProperties.CONNECTION_MANAGER_SHARED, true);

        clientConfig.property(Apache5ClientProperties.REQUEST_CONFIG, requestConfigBuilder.build());
    }
}
