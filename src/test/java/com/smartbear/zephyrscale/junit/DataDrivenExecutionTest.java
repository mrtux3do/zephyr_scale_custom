package com.smartbear.zephyrscale.junit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartbear.zephyrscale.junit.annotation.TestCase;
import com.smartbear.zephyrscale.junit.customformat.CustomFormatContainer;
import com.smartbear.zephyrscale.junit.customformat.CustomFormatExecution;
import com.smartbear.zephyrscale.junit.file.CustomFormatFile;
import net.serenitybdd.junit.runners.SerenityParameterizedRunner;
import net.thucydides.junit.annotations.UseTestDataFrom;
import org.junit.Test;
import org.junit.runner.JUnitCore;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

public class DataDrivenExecutionTest {

    @RunWith(SerenityParameterizedRunner.class)
    @UseTestDataFrom("ten-rows.csv")
    public static class TenRows {
        private String tc;
        private String tcName;
        private String msg;

        public void setTc(String tc) {
            this.tc = tc;
        }

        public void setTcName(String tcName) {
            this.tcName = tcName;
        }

        public void setMsg(String msg) {
            this.msg = msg;
        }

        @Test
        @TestCase(name = "First #tcName")
        public void first() {
            assertNotEquals("Testcase 3", tcName);
        }

        @Test
        @TestCase(name = "Second #tcName")
        public void second() {
        }

        @Test
        public void withoutTestCase() {
        }
    }

    public static class RegularTests {
        @Test
        @TestCase(key = "JQA-T1")
        public void withKey() {
        }

        @Test
        @TestCase(name = "Issue #tcName")
        public void withName() {
        }

        @Test
        public void withoutTestCase() {
        }
    }

    @Test
    public void shouldCreateOneExecutionPerCsvRow() throws Exception {
        List<CustomFormatExecution> executions = run(TenRows.class);

        assertEquals(30, executions.size());
        for (int row = 0; row < 10; row++) {
            String tcName = row == 9 ? "Testcase 10, quoted" : "Testcase " + (row + 1);

            CustomFormatExecution first = find(executions, TenRows.class, "first[" + row + "]");
            assertEquals("First " + tcName, first.getTestCase().getName());
            assertEquals(row == 2 ? "Failed" : "Passed", first.getResult());

            CustomFormatExecution second = find(executions, TenRows.class, "second[" + row + "]");
            assertEquals("Second " + tcName, second.getTestCase().getName());
            assertEquals("Passed", second.getResult());

            assertNull(find(executions, TenRows.class, "withoutTestCase[" + row + "]").getTestCase());
        }
    }

    @Test
    public void shouldSupportTestsWithoutCsvData() throws Exception {
        List<CustomFormatExecution> executions = run(RegularTests.class);

        assertEquals(3, executions.size());
        assertEquals("JQA-T1", find(executions, RegularTests.class, "withKey").getTestCase().getKey());
        assertEquals("Issue #tcName", find(executions, RegularTests.class, "withName").getTestCase().getName());
        assertNull(find(executions, RegularTests.class, "withoutTestCase").getTestCase());
    }

    private List<CustomFormatExecution> run(Class<?> testClass) throws Exception {
        JUnitCore core = new JUnitCore();
        core.addListener(new ExecutionListener());
        core.run(testClass);

        File file = new File(CustomFormatFile.DEFAULT_ZEPHYRSCALE_RESULT_FILE_NAME);
        return new ObjectMapper().readValue(file, CustomFormatContainer.class).getExecutions();
    }

    private CustomFormatExecution find(List<CustomFormatExecution> executions, Class<?> testClass, String method) {
        String source = testClass.getName() + "." + method;
        return executions.stream()
                .filter(execution -> source.equals(execution.getSource()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No execution for " + source));
    }
}
