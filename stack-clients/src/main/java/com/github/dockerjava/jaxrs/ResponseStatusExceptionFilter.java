package com.github.dockerjava.jaxrs;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.dockerjava.api.exception.BadRequestException;
import com.github.dockerjava.api.exception.ConflictException;
import com.github.dockerjava.api.exception.DockerException;
import com.github.dockerjava.api.exception.InternalServerErrorException;
import com.github.dockerjava.api.exception.NotAcceptableException;
import com.github.dockerjava.api.exception.NotFoundException;
import com.github.dockerjava.api.exception.NotModifiedException;
import com.github.dockerjava.api.exception.UnauthorizedException;

import jakarta.ws.rs.client.ClientRequestContext;
import jakarta.ws.rs.client.ClientResponseContext;
import jakarta.ws.rs.client.ClientResponseFilter;
import jakarta.ws.rs.core.MediaType;

/**
 * Jakarta REST port of docker-java's
 * {@code com.github.dockerjava.jaxrs.filter.ResponseStatusExceptionFilter},
 * which is built against {@code javax.ws.rs} and so cannot be registered on a
 * Jakarta client.
 * <p>
 * Turns error responses into docker-java's exceptions, using the
 * {@code message} field of a JSON error body when there is one.
 */
public class ResponseStatusExceptionFilter implements ClientResponseFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(ResponseStatusExceptionFilter.class);

    private final ObjectMapper objectMapper;

    public ResponseStatusExceptionFilter() {
        this(new ObjectMapper());
    }

    public ResponseStatusExceptionFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void filter(ClientRequestContext requestContext, ClientResponseContext responseContext)
            throws IOException {
        int status = responseContext.getStatus();
        switch (status) {
            case 200:
            case 201:
            case 204:
                return;
            case 304:
                throw new NotModifiedException(getBodyAsMessage(responseContext));
            case 400:
                throw new BadRequestException(getBodyAsMessage(responseContext));
            case 401:
                throw new UnauthorizedException(getBodyAsMessage(responseContext));
            case 404:
                throw new NotFoundException(getBodyAsMessage(responseContext));
            case 406:
                throw new NotAcceptableException(getBodyAsMessage(responseContext));
            case 409:
                throw new ConflictException(getBodyAsMessage(responseContext));
            case 500:
                throw new InternalServerErrorException(getBodyAsMessage(responseContext));
            default:
                throw new DockerException(getBodyAsMessage(responseContext), status);
        }
    }

    private String getBodyAsMessage(ClientResponseContext responseContext) {
        if (!responseContext.hasEntity()) {
            return null;
        }

        MediaType mediaType = responseContext.getMediaType();
        Charset charset = StandardCharsets.UTF_8;
        if (mediaType != null && mediaType.getParameters().containsKey(MediaType.CHARSET_PARAMETER)) {
            charset = Charset.forName(mediaType.getParameters().get(MediaType.CHARSET_PARAMETER));
        }

        String message;
        try (InputStream entityStream = responseContext.getEntityStream()) {
            message = new String(entityStream.readAllBytes(), charset);
        } catch (IOException ex) {
            LOGGER.debug("Failed to read error response body: {}", ex.getMessage(), ex);
            return null;
        }

        if (MediaType.APPLICATION_JSON_TYPE.isCompatible(mediaType)) {
            try {
                JsonNode messageNode = objectMapper.readTree(message).get("message");
                if (messageNode != null && messageNode.isTextual()) {
                    message = messageNode.textValue();
                }
            } catch (IOException ex) {
                LOGGER.debug("Failed to unwrap error message: {}", ex.getMessage(), ex);
            }
        }

        return message;
    }
}
