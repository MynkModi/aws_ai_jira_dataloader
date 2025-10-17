package core;

import helper.JiraIssuesLoader;
//import helper.SlackOperations;
import java.sql.Connection;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import com.atlassian.jira.rest.client.api.JiraRestClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.lambda.LambdaClient;

/**
 * Main class for the JIRA Data Loader application.
 * This application provides a command-line interface to fetch different types of JIRA issues
 * and load them into an AWS RDS database via AWS Lambda functions.
 */
public class JiraDataLoader {
	private static final Region AWS_REGION = Region.CA_CENTRAL_1;
	private static final String DB_CONNECTION_STRING = "jdbc:sqlite:jira_issues.db";
	private static final String JIRA_URL = "https://jira.dummyurl.com";
	private static final String LAMBDA_DEFECT_LOADER = "JiraRdsLoaderLambda";
	private static final String LAMBDA_TESTPLAN_LOADER = "JiraRDSLoaderTestPlan";
	private static final String LAMBDA_EPIC_LOADER = "JiraRDSLoaderEpic";
	private static final String LAMBDA_TEST_EXECUTION_LOADER = "JiraRDSLoaderTestExecution";
	private static final String LAMBDA_TEST_LOADER = "JiraRDSLoaderTest";
	private static final String JIRA_USERNAME = "dummyusername";
	protected static final String JIRA_TOKEN="dummytoken";
	//private static final String JIRA_API_TOKEN = jira_api_token";
	private static final String JIRA_PASSWORD = "dummypassword";

	protected static Connection dbConnection;
	protected static BedrockRuntimeClient bedrockClient;
	protected static final Set<String> processedEvents = ConcurrentHashMap.newKeySet();

	protected static LambdaClient lambdaClient = LambdaClient.builder().region(AWS_REGION)
			.credentialsProvider(DefaultCredentialsProvider.create()).build();

	/**
     * The main entry point for the JIRA Data Loader application.
     * It presents a menu to the user to select which JIRA issue types to load.
     * @param args Command line arguments (not used).
     */
	public static void main(String[] args) {
	    Scanner scanner = null;
	    try {
	        scanner = new Scanner(System.in);
	        System.out.println("Select an option:");
	        System.out.println("1. Load Jira Defects Into Database");
	        System.out.println("2. Load Jira Test Plans Into Database");
	        System.out.println("3. Load Both Defects and Test Plans");
	        System.out.println("4. Load Jira Epics Into Database");
	        System.out.println("5. Load Jira Test Executions Into Database");
	        System.out.println("6. Load Jira Tests Into Database");
	        System.out.println("7. Load All Issue Types (Defects, Test Plans, Epics, Test Executions, Tests)");
	        int option = scanner.nextInt();
	        
	        JiraRestClient jiraClient = null;
	        
	        if (option == 1) {
	            jiraClient = JiraIssuesLoader.getJiraRestClient(JIRA_URL, JIRA_USERNAME, JIRA_PASSWORD);
	            String defectJqlQuery = "issueType = \"Defect\" AND project = HTSORDERDE and updated >= -150d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraDefects(jiraClient, defectJqlQuery, LAMBDA_DEFECT_LOADER);
	            System.out.println("Jira defect data loaded to database");
	        }
	        else if (option == 2) {
	            jiraClient = JiraIssuesLoader.getJiraRestClient(JIRA_URL, JIRA_USERNAME, JIRA_PASSWORD);
	            String testPlanJqlQuery = "issueType = \"Test Plan\" AND project = HTSORDERDE and updated >= -240d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraTestPlans(jiraClient, testPlanJqlQuery, LAMBDA_TESTPLAN_LOADER);
	            System.out.println("Jira test plan data loaded to database");
	        }
	        else if (option == 3) {
	            jiraClient = JiraIssuesLoader.getJiraRestClient(JIRA_URL, JIRA_USERNAME, JIRA_PASSWORD);
	            
	            // Load defects
	            String defectJqlQuery = "issueType = \"Defect\" AND project = HTSORDERDE and updated >= -1d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraDefects(jiraClient, defectJqlQuery, LAMBDA_DEFECT_LOADER);
	            System.out.println("Jira defect data loaded to database");
	            
	            // Load test plans
	            String testPlanJqlQuery = "issueType = \"Test Plan\" AND project = HTSORDERDE and updated >= -1d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraTestPlans(jiraClient, testPlanJqlQuery, LAMBDA_TESTPLAN_LOADER);
	            System.out.println("Jira test plan data loaded to database");
	        }
	        else if (option == 4) {
	            jiraClient = JiraIssuesLoader.getJiraRestClient(JIRA_URL, JIRA_USERNAME, JIRA_PASSWORD);
	            String epicJqlQuery = "issueType = \"Epic\" AND project = HTSORDERDE and updated >= -360d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraEpics(jiraClient, epicJqlQuery, LAMBDA_EPIC_LOADER);
	            System.out.println("Jira epic data loaded to database");
	        }
	        else if (option == 5) {
	            jiraClient = JiraIssuesLoader.getJiraRestClient(JIRA_URL, JIRA_USERNAME, JIRA_PASSWORD);
	            String testExecutionJqlQuery = "issueType = \"Test Execution\" AND project = HTSORDERDE and updated >= -120d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraTestExecutions(jiraClient, testExecutionJqlQuery, LAMBDA_TEST_EXECUTION_LOADER);
	            System.out.println("Jira test execution data loaded to database");
	        }
	        else if (option == 6) {
	            jiraClient = JiraIssuesLoader.getJiraRestClient(JIRA_URL, JIRA_USERNAME, JIRA_PASSWORD);
	            String testJqlQuery = "issueType = \"Test\" AND project = HTSORDERDE and updated >= -180d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraTests(jiraClient, testJqlQuery, LAMBDA_TEST_LOADER);
	            System.out.println("Jira test data loaded to database");
	        }
	        else if (option == 7) {
	            jiraClient = JiraIssuesLoader.getJiraRestClient(JIRA_URL, JIRA_USERNAME, JIRA_PASSWORD);
	            
	            // Load all issue types
	            String defectJqlQuery = "issueType = \"Defect\" AND project = HTSORDERDE and updated >= -1d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraDefects(jiraClient, defectJqlQuery, LAMBDA_DEFECT_LOADER);
	            System.out.println("Jira defect data loaded to database");
	            
	            String testPlanJqlQuery = "issueType = \"Test Plan\" AND project = HTSORDERDE and updated >= -1d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraTestPlans(jiraClient, testPlanJqlQuery, LAMBDA_TESTPLAN_LOADER);
	            System.out.println("Jira test plan data loaded to database");
	            
	            String epicJqlQuery = "issueType = \"Epic\" AND project = HTSORDERDE and updated >= -1d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraEpics(jiraClient, epicJqlQuery, LAMBDA_EPIC_LOADER);
	            System.out.println("Jira epic data loaded to database");
	            
	            String testExecutionJqlQuery = "issueType = \"Test Execution\" AND project = HTSORDERDE and updated >= -1d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraTestExecutions(jiraClient, testExecutionJqlQuery, LAMBDA_TEST_EXECUTION_LOADER);
	            System.out.println("Jira test execution data loaded to database");
	            
	            String testJqlQuery = "issueType = \"Test\" AND project = HTSORDERDE and updated >= -1d ORDER BY summary ASC";
	            JiraIssuesLoader.loadJiraTests(jiraClient, testJqlQuery, LAMBDA_TEST_LOADER);
	            System.out.println("Jira test data loaded to database");
	        }
	        else {
	            System.out.println("Invalid Entry. Exiting...");
	        }
	        
	    } catch (Exception e) {
	        e.printStackTrace();
	        closeConnections();
	    }
	    finally {
	        if (scanner != null) {
	            scanner.close();
	        }
	    }
	}
	
	/**
     * Closes database and AWS service client connections.
     */
	protected static void closeConnections() {
		try {
			if (dbConnection != null)
				dbConnection.close();
			if (bedrockClient != null)
				bedrockClient.close();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

}