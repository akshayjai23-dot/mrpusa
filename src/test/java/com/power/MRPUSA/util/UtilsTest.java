package com.power.MRPUSA.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.test.util.ReflectionTestUtils;

class UtilsTest {

    @Test
    void decryptReturnsDecodedValueForEncWrappedInput() {
        String encoded = Base64.getEncoder().encodeToString("s3cret".getBytes(StandardCharsets.UTF_8));

        assertEquals("s3cret", Utils.decrypt("ENC(" + encoded + ")"));
    }

    @Test
    void decryptReturnsInputUnchangedWhenNotEncWrapped() {
        assertEquals("plain-value", Utils.decrypt("plain-value"));
    }

    @Test
    void decryptReturnsInputUnchangedForPartialEncMarker() {
        assertEquals("ENC(abc", Utils.decrypt("ENC(abc"));
    }

    @Test
    void initPopulatesDeviceApiHeadersWithDecryptedKey() {
        String encoded = Base64.getEncoder().encodeToString("api-key".getBytes(StandardCharsets.UTF_8));
        Utils utils = new Utils();
        utils.X_API_USER = "api-user";
        utils.X_API_KEY = "ENC(" + encoded + ")";

        ReflectionTestUtils.invokeMethod(utils, "init");

        HttpEntity<String> entity = Utils.deviceApiHeaders;
        assertNotNull(entity);
        assertEquals("", entity.getBody());
        assertEquals("api-user", entity.getHeaders().getFirst("x-api-user"));
        assertEquals("api-key", entity.getHeaders().getFirst("x-api-key"));
    }
}
