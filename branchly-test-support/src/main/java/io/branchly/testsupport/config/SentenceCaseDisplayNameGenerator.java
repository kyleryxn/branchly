package io.branchly.testsupport.config;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.DisplayNameGenerator;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Displays Given-When-Then test method names as sentences: underscores become {@code ", "}, camelCase
 * becomes separate words, and only the first letter is capitalized.
 *
 * <p>Registered for all tests in {@code junit-platform.properties}. Class names are left as they are, and
 * an explicit {@code @DisplayName} still wins. A parameterized test's individual cases keep the
 * {@code name} pattern from {@code @ParameterizedTest}.
 */
public class SentenceCaseDisplayNameGenerator extends DisplayNameGenerator.Standard {

    /** Word breaks inside one camelCase part: aB, the end of an acronym (HTTPStatus), and letter/digit edges. */
    private static final String WORD_BREAK =
        "(?<=[a-z])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])|(?<=[A-Za-z])(?=\\d)|(?<=\\d)(?=[A-Za-z])";

    @Override
    @NullMarked
    public String generateDisplayNameForClass(Class<?> testClass) {
        return super.generateDisplayNameForClass(testClass);
    }

    @Override
    @NullMarked
    public String generateDisplayNameForNestedClass(List<Class<?>> enclosingInstanceTypes, Class<?> nestedClass) {
        return super.generateDisplayNameForNestedClass(enclosingInstanceTypes, nestedClass);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Returns the method name as a sentence, without the parameter types the standard generator appends.
     */
    @Override
    @NullMarked
    public String generateDisplayNameForMethod(List<Class<?>> enclosingInstanceTypes, Class<?> testClass, Method testMethod) {
        return toSentence(testMethod.getName());
    }

    /**
     * Converts a method name to a sentence.
     *
     * @param methodName a name such as {@code givenLeapYear_whenCreatingFebruary29_thenDateIsAccepted}
     * @return the sentence, e.g. {@code "Given leap year, when creating february 29, then date is accepted"},
     *         or {@code methodName} unchanged if it has no letters or digits
     */
    public static String toSentence(String methodName) {
        String sentence = Arrays.stream(methodName.split("_"))
            .filter(part -> !part.isEmpty())
            .map(part -> String.join(" ", part.split(WORD_BREAK)))
            .collect(Collectors.joining(", "))
            .toLowerCase(Locale.ROOT);

        if (sentence.isEmpty()) {
            return methodName;
        }

        return sentence.substring(0, 1).toUpperCase(Locale.ROOT) + sentence.substring(1);
    }

}
