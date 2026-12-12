
package com.cashflow.backend.cardcrawler;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CardDiscoveryService {

    private static final List<String> LIST_URLS = List.of(
        "https://www.shinhancard.com/pconts/html/landing/searchcard.html",
        "https://www.shinhancard.com/pconts/html/card/CONFM70045/CONFM70045R01.html",
        "https://www.shinhancard.com/pconts/html/landing/bestCardC.html"
    );

    private static final Pattern CARD_URL = Pattern.compile(
        "(?:https://www\\.shinhancard\\.com)?"
        + "(/pconts/html/card/apply/"
        + "(?:credit|check)/\\d+_\\d+\\.html)"
    );

    public List<String> discoverShinhanCards() {

        ChromeOptions options = new ChromeOptions();

        options.addArguments(
            "--headless=new",
            "--window-size=1920,1080",
            "--disable-dev-shm-usage"
        );

        WebDriver driver = new ChromeDriver(options);

        Set<String> urls = new LinkedHashSet<>();

        try {

            driver.manage().timeouts()
                .pageLoadTimeout(Duration.ofSeconds(40));

            driver.manage().timeouts()
                .scriptTimeout(Duration.ofSeconds(20));

            for (String listUrl : LIST_URLS) {

                try {

                    driver.get(listUrl);

                    Thread.sleep(3000);

                    extractUrls(driver, urls);

                    for (int i = 0; i < 15; i++) {

                        JavascriptExecutor js =
                            (JavascriptExecutor) driver;

                        Object clicked = js.executeScript("""
                            const elements = [
                                ...document.querySelectorAll(
                                    'button, a'
                                )
                            ];

                            const button = elements.find(e =>
                                e.innerText.trim() === '더보기'
                                && e.getClientRects().length > 0
                                && !e.disabled
                            );

                            if (!button) return false;

                            button.click();
                            return true;
                            """);

                        if (!Boolean.TRUE.equals(clicked)) {
                            break;
                        }

                        Thread.sleep(1200);

                        extractUrls(driver, urls);
                    }

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();

                    throw new IllegalStateException(
                        "카드 탐색 작업 중단", e
                    );

                } catch (RuntimeException e) {

                    System.err.println(
                        "카드 목록 탐색 실패: "
                        + listUrl + " / " + e.getMessage()
                    );
                }
            }

        } finally {

            driver.quit();
        }

        if (urls.isEmpty()) {
            throw new IllegalStateException(
                "카드상품 URL을 발견하지 못했습니다."
            );
        }

        return List.copyOf(urls);
    }

    private void extractUrls(
            WebDriver driver,
            Set<String> urls
    ) {

        String html = driver.getPageSource();

        Matcher matcher = CARD_URL.matcher(html);

        while (matcher.find()) {

            urls.add(
                "https://www.shinhancard.com"
                + matcher.group(1)
            );
        }
    }
}
