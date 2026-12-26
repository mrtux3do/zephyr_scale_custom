package com.smartbear.zephyrscale.junit.data;

import net.serenitybdd.junit.runners.DataDrivenAnnotations;
import net.thucydides.core.model.DataTable;
import net.thucydides.junit.annotations.UseTestDataFrom;
import org.junit.runner.Description;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Links a test run by SerenityParameterizedRunner to its row in the @UseTestDataFrom CSV file.
 * The runner names each run "method[n]", where n is the zero-based index of the data row.
 */
public class TestDataRow {

    private static final Logger LOGGER = LoggerFactory.getLogger(TestDataRow.class);
    private static final Pattern ROW_INDEX_PATTERN = Pattern.compile("\\[([0-9]+)]$");

    private TestDataRow() {
    }

    public static boolean isDataDriven(Description description) {
        Class<?> testClass = description.getTestClass();
        return testClass != null && testClass.isAnnotationPresent(UseTestDataFrom.class);
    }

    /**
     * Replaces each "#column" in the text with the value of that column in the row of the given test.
     */
    public static String replaceVariables(String text, Description description) {
        if (!text.contains("#") || !isDataDriven(description)) {
            return text;
        }

        Matcher rowIndex = ROW_INDEX_PATTERN.matcher(description.getMethodName());
        if (!rowIndex.find()) {
            return text;
        }

        try {
            // Same reader as the runner, so paths, separators and quotes are handled identically
            DataTable table = DataDrivenAnnotations.forClass(description.getTestClass()).getParametersTableFromTestDataSource();
            List<String> values = table.getRows().get(Integer.parseInt(rowIndex.group(1))).getStringValues();
            return replaceVariables(text, table.getHeaders(), values);
        } catch (Throwable e) {
            LOGGER.error("[ERROR - Zephyr Scale] Could not read the test data of " + description.getDisplayName(), e);
            return text;
        }
    }

    private static String replaceVariables(String text, List<String> headers, List<String> values) {
        List<Integer> columns = new ArrayList<>();
        for (int column = 0; column < headers.size(); column++) {
            columns.add(column);
        }
        // Longest name first, so that a column "tc" does not replace part of "#tcName"
        columns.sort(Comparator.comparing((Integer column) -> headers.get(column).length()).reversed());

        for (Integer column : columns) {
            text = text.replace("#" + headers.get(column), values.get(column));
        }
        return text;
    }
}
