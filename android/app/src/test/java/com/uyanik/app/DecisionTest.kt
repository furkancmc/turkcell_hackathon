package com.uyanik.app

import com.uyanik.app.ml.Alert
import com.uyanik.app.ml.Decision
import org.junit.Assert.assertEquals
import org.junit.Test

class DecisionTest {
    @Test fun noSignalIsGreen() = assertEquals(Alert.GREEN, Decision.decide(emptySet()))
    @Test fun weakSignalIsYellow() {
        assertEquals(Alert.YELLOW, Decision.decide(setOf("kurye_teslim")))
        assertEquals(Alert.YELLOW, Decision.decide(setOf("gizlilik_telkini")))
        assertEquals(Alert.YELLOW, Decision.decide(setOf("resmi_kimlik_iddiasi")))
    }
    @Test fun twoStrongIsRed() = assertEquals(Alert.RED, Decision.decide(setOf("resmi_kimlik_iddiasi", "para_altin_talebi")))
    @Test fun strongPlusSecrecyIsRed() = assertEquals(Alert.RED, Decision.decide(setOf("para_altin_talebi", "gizlilik_telkini")))
}
