package goodnights.events.webdriver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

class PageLoaderTest {

    private static final String URL = "https://www.goodnightscomedy.com/events";
    private final WebDriver driver = mock(WebDriver.class);
    private final PageLoader loader =
        new PageLoader(driver, Duration.ofMillis(50), Duration.ZERO);

    @Test
    void loadPageRetriesUntilTheContentAppears() {
        // The first wait polls twice before it times out
        final NoSuchElementException missing = new NoSuchElementException("missing");
        when(driver.findElement(By.cssSelector(".events-list")))
            .thenThrow(missing, missing)
            .thenReturn(mock(WebElement.class));
        when(driver.getPageSource()).thenReturn("<html><body><h1>Events</h1></body></html>");

        final Document doc = loader.loadPage(URL, ".events-list");

        assertThat(doc.selectFirst("h1").text()).isEqualTo("Events");
        verify(driver, times(2)).get(URL);
    }

    @Test
    void loadPageRetriesWhenTheNavigationItselfTimesOut() {
        doThrow(new TimeoutException("renderer")).doNothing().when(driver).get(URL);
        when(driver.findElement(By.cssSelector(".events-list")))
            .thenReturn(mock(WebElement.class));
        when(driver.getPageSource()).thenReturn("<html></html>");

        loader.loadPage(URL, ".events-list");

        verify(driver, times(2)).get(URL);
    }

    @Test
    void loadPageGivesUpAfterThreeAttempts() {
        when(driver.findElement(By.cssSelector(".events-list")))
            .thenThrow(new NoSuchElementException("missing"));

        assertThatThrownBy(() -> loader.loadPage(URL, ".events-list"))
            .isInstanceOf(TimeoutException.class);
        verify(driver, times(3)).get(URL);
    }
}
