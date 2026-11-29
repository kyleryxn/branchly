package io.branchly.testsupport.config;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for {@link SentenceCaseDisplayNameGenerator}.
 */
class SentenceCaseDisplayNameGeneratorTest {

    /**
     * Method names become sentence-case sentences with comma-separated parts.
     *
     * @param methodName the test method name
     * @param expected   the expected display name
     */
    @ParameterizedTest(name = "{0}")
    @CsvFileSource(resources = "/sentence-case-display-names.csv", delimiter = '|', numLinesToSkip = 1)
    void givenMethodName_whenConvertingToSentence_thenSentenceCaseWithCommas(String methodName, String expected) {
        // Given: the parameters

        // When
        String sentence = SentenceCaseDisplayNameGenerator.toSentence(methodName);

        // Then
        assertEquals(expected, sentence);
    }

}