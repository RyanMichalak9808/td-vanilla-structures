package io.github.tdexpeditions;

import io.github.tdexpeditions.api.WonderSitesApi;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The reflection contract Turbocharged Terrain Diffusion's {@code /td-explore-bonus} relies on. Changing any of this
 * breaks the map layer in already-released TTD jars, so bump {@link WonderSitesApi#API_VERSION} instead.
 */
class WonderSitesApiTest {
    @Test
    void reflectionContractIsStable() throws Exception {
        Class<?> api = Class.forName("io.github.tdexpeditions.api.WonderSitesApi");
        Method snapshot = api.getMethod("snapshot", net.minecraft.server.MinecraftServer.class);
        assertTrue(Modifier.isStatic(snapshot.getModifiers()));
        assertEquals(List.class, snapshot.getReturnType());
        Method version = api.getMethod("apiVersion");
        assertTrue(Modifier.isStatic(version.getModifiers()));
        assertEquals(1, version.invoke(null));
    }

    @Test
    void noServerMeansNoWonders() {
        assertTrue(WonderSitesApi.snapshot(null).isEmpty());
    }
}
