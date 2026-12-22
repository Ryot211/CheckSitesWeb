package com.bryangallardo.detector;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Sin listas de phishing: este test solo verifica que la aplicación arranca, sin descargar nada.
@SpringBootTest(properties = "detector.phishing-lists.urls=")
class DetectorBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
