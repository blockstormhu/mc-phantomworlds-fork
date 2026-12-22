package me.lokka30.phantomworlds.misc;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerVersionTest {

  @ParameterizedTest
  @ValueSource(strings = { "1.7.10-R0.1-SNAPSHOT", "1.8.8-R0.1-SNAPSHOT", "1.12.2-R0.1-SNAPSHOT", "1.17-R0.1-SNAPSHOT", "1.17.1-R0.1-SNAPSHOT" })
  void oldServersAreOld(final String version) {

    assertTrue(Utils.isOneSeventeen(version));
  }

  @ParameterizedTest
  @ValueSource(strings = { "1.18-R0.1-SNAPSHOT", "1.20.5-R0.1-SNAPSHOT", "1.21.7-R0.1-SNAPSHOT", "1.21.8-R0.1-SNAPSHOT",
                           "1.21.10-R0.1-SNAPSHOT", "1.21.11-R0.1-SNAPSHOT", "26.1.2.build.5-stable", "26.2-R0.1-SNAPSHOT", "unknown" })
  void newServersAreNotTakenForOldOnes(final String version) {

    assertFalse(Utils.isOneSeventeen(version));
  }

  @Test
  void endlessEffectsLastAsLongAsPossibleBefore1194() {

    assertEquals(Integer.MAX_VALUE, Utils.effectDuration(-1, "1.8.8-R0.1-SNAPSHOT"));
    assertEquals(Integer.MAX_VALUE, Utils.effectDuration(-1, "1.19.3-R0.1-SNAPSHOT"));
    assertEquals(-1, Utils.effectDuration(-1, "1.19.4-R0.1-SNAPSHOT"));
    assertEquals(-1, Utils.effectDuration(-1, "26.1.2.build.5-stable"));
    assertEquals(200, Utils.effectDuration(200, "1.8.8-R0.1-SNAPSHOT"));
  }

  @Test
  void ourBuildsAreComparedWithTheUpstreamVersion() {

    assertEquals("2.2.0", UpdateChecker.upstreamVersion("2.2.0-bs.2"));
    assertEquals("2.2.0", UpdateChecker.upstreamVersion("2.2.0-bs.2-rc.1"));
    assertEquals("2.2.0", UpdateChecker.upstreamVersion("2.2.0"));
  }

  @Test
  void aLeadingSlashIsRemovedFromTheServerPropertiesPath() {

    assertEquals("config/server.properties", Utils.stripLeadingSlash("/config/server.properties"));
    assertEquals("0/server.properties", Utils.stripLeadingSlash("0/server.properties"));
  }
}
