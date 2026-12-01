package rocks.konrath.inexogy;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;

import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusTest;
import rocks.konrath.inexogy.client.FakeInexogyApi;

/**
 * Verifies that the old configuration names from the Discovergy era
 * ({@code discovergy.*} / {@code DISCOVERGY_*}) still work.
 */
@QuarkusTest
@WithTestResource(LegacyConfigTest.LegacyFakeInexogyApi.class)
class LegacyConfigTest {

	public static class LegacyFakeInexogyApi extends FakeInexogyApi {
		@Override
		public Map<String, String> start() {
			return super.start().entrySet().stream()
					.collect(Collectors.toMap(e -> e.getKey().replaceFirst("^inexogy\\.", "discovergy."), Map.Entry::getValue));
		}
	}

	@Test
	void legacyPropertyNamesStillWork() {
		given()
				.when().get("/last_reading/abc123")
				.then()
				.statusCode(200)
				.body(is(FakeInexogyApi.LAST_READING));
	}
}
