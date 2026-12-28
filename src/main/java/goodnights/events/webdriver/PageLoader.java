package goodnights.events.webdriver;

import static java.util.Objects.requireNonNull;

import java.time.Duration;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loads web pages using Selenium and parses them with JSoup.
 */
public record PageLoader(WebDriver driver, Duration timeout, Duration retryDelay) {

    private static final int MAX_ATTEMPTS = 3;
    private static final Duration DEFAULT_RETRY_DELAY = Duration.ofSeconds(30);
    private static final Logger LOG = LoggerFactory.getLogger(PageLoader.class);

    /**
     * Creates a new PageLoader.
     *
     * @param driver     the WebDriver to use
     * @param timeout    the page load timeout
     * @param retryDelay the pause before loading a page again
     */
    public PageLoader {
        requireNonNull(driver);
        requireNonNull(timeout);
        requireNonNull(retryDelay);
    }

    /**
     * Creates a new PageLoader with the default retry delay.
     *
     * @param driver  the WebDriver to use
     * @param timeout the page load timeout
     */
    public PageLoader(final WebDriver driver, final Duration timeout) {
        this(driver, timeout, DEFAULT_RETRY_DELAY);
    }

    /**
     * Loads a page and returns it as a JSoup Document. The site sometimes answers with a
     * "queue full" page instead of the content, so a timeout is retried.
     *
     * @param url      the URL to load
     * @param selector the CSS selector to wait for
     * @return JSoup Document containing the page HTML
     */
    public Document loadPage(final String url, final String selector) {
        requireNonNull(url, "url must not be null");
        requireNonNull(selector, "selector must not be null");

        for (int attempt = 1; ; attempt++) {
            LOG.info("Loading page: {} (attempt {}/{})", url, attempt, MAX_ATTEMPTS);
            try {
                driver.get(url);
                new WebDriverWait(driver, timeout)
                    .until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(selector)));
                return Jsoup.parse(requireNonNull(driver.getPageSource()));
            } catch (final TimeoutException e) {
                LOG.warn("Timed out waiting for '{}' at {}", selector, url);
                if (attempt == MAX_ATTEMPTS) {
                    throw e;
                }
                pause();
            }
        }
    }

    private void pause() {
        try {
            Thread.sleep(retryDelay.toMillis());
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting to retry", e);
        }
    }
}
