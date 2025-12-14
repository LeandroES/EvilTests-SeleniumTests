import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.DisplayName.class)
public class FormsSectionSeleniumTests {

    private WebDriver driver;
    private WebDriverWait wait;

    private static final String BASE = "https://testpages.eviltester.com/pages/forms";
    private static final String URL_BASIC_INPUTS     = BASE + "/basic-inputs/";
    private static final String URL_NUMBER_INPUTS    = BASE + "/number-inputs/";
    private static final String URL_TEXT_INPUTS      = BASE + "/text-inputs/";
    private static final String URL_OTHER_TEXT       = BASE + "/other-text/";
    private static final String URL_SPECIAL_FORMATS  = BASE + "/special-formats/";
    private static final String URL_HTML_FORM        = BASE + "/html-form/";
    private static final String URL_AJAX             = BASE + "/ajax/";
    private static final String URL_JS_VALIDATION    = BASE + "/javascript-validation/";

    @BeforeAll
    static void setupClass() {
        WebDriverManager.chromedriver().setup();
    }

    @BeforeEach
    void setup() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--window-size=1920,1080");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");

        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(12));
    }

    @AfterEach
    void teardown() {
        if (driver != null) driver.quit();
    }

    // ------------------------ Helpers ------------------------

    private void open(String url) {
        driver.get(url);
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));
    }

    /** Click por texto sobre <a>, <button> o <input value="..."> */
    private void clickControlByText(String text) {
        List<By> candidates = List.of(
                By.xpath("//button[normalize-space()='" + text + "']"),
                By.xpath("//a[normalize-space()='" + text + "']"),
                By.xpath("//input[@value='" + text + "']")
        );
        for (By by : candidates) {
            List<WebElement> els = driver.findElements(by);
            if (!els.isEmpty()) {
                safeClick(els.get(0));
                return;
            }
        }
        throw new NoSuchElementException("No encontré control con texto/value: " + text);
    }

    private WebElement first(By by) {
        return wait.until(ExpectedConditions.presenceOfElementLocated(by));
    }

    private List<WebElement> all(By by) {
        return driver.findElements(by);
    }

    private void assertUrlChanged(String oldUrl) {
        wait.until(ExpectedConditions.not(ExpectedConditions.urlToBe(oldUrl)));
        assertNotEquals(oldUrl, driver.getCurrentUrl(), "Se esperaba navegación a otra página.");
    }

    private void selectByVisibleTextIfPresent(Select select, String visibleText, int fallbackIndex) {
        var options = select.getOptions().stream().map(WebElement::getText).toList();
        if (options.stream().anyMatch(t -> Objects.equals(t.trim(), visibleText))) {
            select.selectByVisibleText(visibleText);
        } else {
            select.selectByIndex(Math.min(fallbackIndex, select.getOptions().size() - 1));
        }
    }

    private String safeSelectedText(Select s) {
        return s.getAllSelectedOptions().stream()
                .map(e -> e.getText().trim())
                .filter(t -> !t.isBlank())
                .findFirst()
                .orElse("");
    }

    private void scrollCenter(WebElement el) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center', inline:'center'});", el);
    }

    private void safeClick(WebElement el) {
        wait.until(ExpectedConditions.visibilityOf(el));
        scrollCenter(el);
        wait.until(ExpectedConditions.elementToBeClickable(el));

        try {
            el.click();
            return;
        } catch (ElementClickInterceptedException ignored) {
            // intento "real" como usuario
        }

        try {
            new Actions(driver)
                    .moveToElement(el)
                    .pause(Duration.ofMillis(80))
                    .click()
                    .perform();
            return;
        } catch (Exception ignored) {
            // fallback definitivo
        }

        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
    }

    // ------------------------ Tests (10) ------------------------

    @Test
    @DisplayName("01) Basic Inputs: seleccionar checkbox y radio")
    void basicInputs_selectCheckboxAndRadio() {
        open(URL_BASIC_INPUTS);

        WebElement checkbox = first(By.cssSelector("input[type='checkbox']"));
        if (!checkbox.isSelected()) checkbox.click();
        assertTrue(checkbox.isSelected(), "El checkbox debería quedar seleccionado.");

        List<WebElement> radios = all(By.cssSelector("input[type='radio']"));
        assertTrue(radios.size() >= 2);

        WebElement r = radios.get(1);
        String id = r.getAttribute("id");

        if (id != null && !id.isBlank() && !driver.findElements(By.cssSelector("label[for='" + id + "']")).isEmpty()) {
            WebElement label = driver.findElement(By.cssSelector("label[for='" + id + "']"));
            safeClick(label);
        } else {
            safeClick(r); // fallback
        }
        assertTrue(radios.get(1).isSelected(), "Radio #2 debería estar seleccionado.");
        assertFalse(radios.get(0).isSelected(), "Radio #1 debería quedar deseleccionado.");
    }

    @Test
    @DisplayName("02) Number Inputs: Add Validation Attributes agrega min/max/step")
    void numberInputs_addValidationAddsMinMaxStep() {
        open(URL_NUMBER_INPUTS);

        clickControlByText("Add Validation Attributes");

        WebElement number = first(By.cssSelector("input[type='number']"));
        assertNotNull(number.getAttribute("min"), "min debería existir tras activar validación.");
        assertNotNull(number.getAttribute("max"), "max debería existir tras activar validación.");
        assertNotNull(number.getAttribute("step"), "step debería existir tras activar validación.");

        assertFalse(number.getAttribute("min").isBlank(), "min no debería estar vacío.");
        assertFalse(number.getAttribute("max").isBlank(), "max no debería estar vacío.");
        assertFalse(number.getAttribute("step").isBlank(), "step no debería estar vacío.");
    }

    @Test
    @DisplayName("03) Number Inputs: setear valores en number y range")
    void numberInputs_canSetNumberAndRangeValues() {
        open(URL_NUMBER_INPUTS);

        WebElement number = first(By.cssSelector("input[type='number']"));
        number.clear();
        number.sendKeys("7");
        assertEquals("7", number.getAttribute("value"));

        WebElement range = first(By.cssSelector("input[type='range']"));
        // Range a veces no se puede clear() de forma estándar; set por JS para evitar flakiness
        ((JavascriptExecutor) driver).executeScript("arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('input'));",
                range, "3");
        assertEquals("3", range.getAttribute("value"));
    }

    @Test
    @DisplayName("04) Text Inputs: Make All Fields required aplica atributo required")
    void textInputs_makeAllRequiredAddsRequiredAttr() {
        open(URL_TEXT_INPUTS);

        clickControlByText("Make All Fields - required");

        // al menos un input de captura debería quedar required
        List<WebElement> inputs = all(By.cssSelector("form input, form textarea, form select"));
        boolean anyRequired = inputs.stream()
                .filter(el -> {
                    String tag = el.getTagName().toLowerCase();
                    if (tag.equals("input")) {
                        String type = (el.getAttribute("type") == null) ? "" : el.getAttribute("type").toLowerCase();
                        return !List.of("submit", "reset", "button", "image").contains(type);
                    }
                    return true;
                })
                .anyMatch(el -> el.getAttribute("required") != null);

        assertTrue(anyRequired, "Se esperaba que al menos un campo quede con atributo required.");
    }

    @Test
    @DisplayName("05) Text Inputs: Add Validation Attributes agrega algún pattern/minlength/maxlength")
    void textInputs_addValidationAddsPatternOrLengthConstraints() {
        open(URL_TEXT_INPUTS);

        clickControlByText("Add Validation Attributes");

        List<WebElement> inputs = all(By.cssSelector("form input, form textarea"));
        boolean anyConstraint = inputs.stream().anyMatch(el ->
                el.getAttribute("pattern") != null ||
                        el.getAttribute("minlength") != null ||
                        el.getAttribute("maxlength") != null
        );

        assertTrue(anyConstraint, "Se esperaba al menos una restricción (pattern/minlength/maxlength) tras activar validación.");
    }

    @Test
    @DisplayName("06) Other Text: seleccionar dropdown + multiselect y enviar (Send Inputs)")
    void otherText_selectDropdownAndMultiSelect_submit() {
        open(URL_OTHER_TEXT);

        Select dropdown = new Select(first(By.cssSelector("select:not([multiple])")));
        selectByVisibleTextIfPresent(dropdown, "Selection Item 2", 1);
        String chosenDropdown = safeSelectedText(dropdown);

        Select multi = new Select(first(By.cssSelector("select[multiple]")));
        // elegimos 2 opciones (índices 0 y 1, si existen)
        if (multi.getOptions().size() >= 2) {
            multi.deselectAll();
            multi.selectByIndex(0);
            multi.selectByIndex(1);
        }
        String chosenMulti0 = multi.getAllSelectedOptions().get(0).getText().trim();

        String oldUrl = driver.getCurrentUrl();
        clickControlByText("Send Inputs");
        assertUrlChanged(oldUrl);

        String src = driver.getPageSource();
        assertTrue(src.contains(chosenDropdown) || chosenDropdown.isBlank(), "La página de resultados debería incluir el valor del dropdown.");
        assertTrue(src.contains(chosenMulti0), "La página de resultados debería incluir al menos una opción del multiselect.");
    }

    @Test
    @DisplayName("07) Special Formats: cargar archivo + setear date/time y enviar")
    void specialFormats_fileUploadAndDateTime_submit() throws Exception {
        open(URL_SPECIAL_FORMATS);

        // setear algunos inputs HTML5
        WebElement date = first(By.cssSelector("input[type='date']"));
        date.sendKeys("2025-12-14");

        WebElement time = first(By.cssSelector("input[type='time']"));
        time.sendKeys("09:30");

        WebElement color = first(By.cssSelector("input[type='color']"));
        ((JavascriptExecutor) driver).executeScript("arguments[0].value = '#ff0000';", color);

        // upload: input[type=file]
        Path tmp = Files.createTempFile("selenium-upload-", ".txt");
        Files.writeString(tmp, "hola testpages");
        WebElement file = first(By.cssSelector("input[type='file']"));
        file.sendKeys(tmp.toFile().getAbsolutePath());

        String oldUrl = driver.getCurrentUrl();
        clickControlByText("Send Inputs"); // bypass posible de validaciones front
        assertUrlChanged(oldUrl);

        String src = driver.getPageSource();
        assertTrue(src.contains("2025-12-14"), "Resultados deberían reflejar la fecha enviada.");
        assertTrue(src.contains("09:30"), "Resultados deberían reflejar la hora enviada.");
        assertTrue(src.contains(tmp.getFileName().toString()), "Resultados deberían reflejar el nombre del archivo enviado.");
    }

    @Test
    @DisplayName("08) HTML Form: completar y submit (verifica echo de username y comment)")
    void htmlForm_completeSubmission_echoesKeyValues() throws Exception {
        open(URL_HTML_FORM);

        WebElement username = first(By.cssSelector("input[type='text']"));
        username.clear();
        username.sendKeys("leandro");

        WebElement password = first(By.cssSelector("input[type='password']"));
        password.clear();
        password.sendKeys("Secr3t!");

        WebElement textarea = first(By.cssSelector("textarea"));
        textarea.clear();
        textarea.sendKeys("comentario de prueba");

        // checkbox + radio (si existen)
        List<WebElement> checks = all(By.cssSelector("input[type='checkbox']"));
        if (!checks.isEmpty() && !checks.get(0).isSelected()) checks.get(0).click();

        List<WebElement> radios = all(By.cssSelector("input[type='radio']"));
        if (radios.size() >= 2) radios.get(1).click();

        // dropdown + multiselect (si existen)
        List<WebElement> selects = all(By.cssSelector("select"));
        if (!selects.isEmpty()) {
            Select dd = new Select(selects.get(0));
            if (!dd.getOptions().isEmpty()) dd.selectByIndex(Math.min(1, dd.getOptions().size() - 1));
        }
        List<WebElement> multiSelects = all(By.cssSelector("select[multiple]"));
        if (!multiSelects.isEmpty()) {
            Select ms = new Select(multiSelects.get(0));
            if (ms.getOptions().size() >= 2) {
                ms.deselectAll();
                ms.selectByIndex(0);
                ms.selectByIndex(1);
            }
        }

        // submit
        String oldUrl = driver.getCurrentUrl();
        List<WebElement> submitCandidates = all(By.cssSelector("input[type='submit'], button[type='submit']"));
        assertFalse(submitCandidates.isEmpty(), "Se esperaba un control submit en el HTML Form.");
        submitCandidates.get(0).click();

        assertUrlChanged(oldUrl);
        String src = driver.getPageSource();
        assertTrue(src.contains("leandro"), "Resultados deberían incluir el username enviado.");
        assertTrue(src.contains("comentario de prueba"), "Resultados deberían incluir el comentario enviado.");
    }

    @Test
    @DisplayName("09) Ajax: esperar población dinámica de Language y submit (Code In It)")
    void ajax_dynamicSelect_waitAndSubmit() {
        open(URL_AJAX);

        List<WebElement> selects = all(By.cssSelector("select"));
        assertTrue(selects.size() >= 2, "Se esperaban 2 selects (Category y Language).");

        Select category = new Select(selects.get(0));
        Select language = new Select(selects.get(1));

        selectByVisibleTextIfPresent(category, "Web", 1);

        // sincronización: esperar hasta que el segundo combo tenga más de 1 opción utilizable
        wait.until(d -> language.getOptions().size() >= 2);

        selectByVisibleTextIfPresent(language, "Javascript", 1);

        String chosenCategory = safeSelectedText(category);
        String chosenLanguage = safeSelectedText(language);

        String oldUrl = driver.getCurrentUrl();
        clickControlByText("Code In It");
        assertUrlChanged(oldUrl);

        String src = driver.getPageSource();
        assertTrue(src.contains(chosenCategory), "Resultados deberían incluir Category seleccionado.");
        assertTrue(src.contains(chosenLanguage), "Resultados deberían incluir Language seleccionado.");
    }

    @Test
    @DisplayName("10) JavaScript Validation: inválido no navega; válido sí navega y refleja valores")
    void jsValidation_invalidBlocks_validSubmits() {
        open(URL_JS_VALIDATION);

        WebElement text = first(By.cssSelector("input[type='text']"));
        WebElement number = first(By.cssSelector("input[type='number']"));

        // caso inválido (>=30): submit NO debería navegar
        text.clear();
        text.sendKeys("31");
        number.clear();
        number.sendKeys("31");

        String urlBeforeInvalidSubmit = driver.getCurrentUrl();
        // botón "Submit Value" (si existe), si no: cualquier submit
        try {
            clickControlByText("Submit Value");
        } catch (NoSuchElementException ignored) {
            WebElement submit = first(By.cssSelector("input[type='submit'], button[type='submit']"));
            submit.click();
        }

        // damos una pequeña ventana y validamos que NO cambió URL
        wait.until(d -> d.getCurrentUrl().equals(urlBeforeInvalidSubmit));
        assertEquals(urlBeforeInvalidSubmit, driver.getCurrentUrl(), "Con valores inválidos no debería enviarse el formulario.");

        // caso válido (<30): submit SÍ debería navegar
        text.clear();
        text.sendKeys("29");
        number.clear();
        number.sendKeys("29");

        String urlBeforeValidSubmit = driver.getCurrentUrl();
        try {
            clickControlByText("Submit Value");
        } catch (NoSuchElementException ignored) {
            WebElement submit = first(By.cssSelector("input[type='submit'], button[type='submit']"));
            submit.click();
        }

        assertUrlChanged(urlBeforeValidSubmit);
        String src = driver.getPageSource();
        assertTrue(src.contains("29"), "Resultados deberían reflejar los valores válidos enviados.");
    }
}
