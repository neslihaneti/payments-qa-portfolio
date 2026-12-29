package sat.bdd;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;

@CucumberOptions(features = "classpath:features", glue = "sat.bdd", plugin = {"summary"})
public class RunCucumberTest extends AbstractTestNGCucumberTests { }
