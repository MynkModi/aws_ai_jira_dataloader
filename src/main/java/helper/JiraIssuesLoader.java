package helper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;
import com.atlassian.jira.rest.client.api.JiraRestClient;
import com.atlassian.jira.rest.client.api.domain.Issue;
import com.atlassian.jira.rest.client.api.domain.SearchResult;
import com.atlassian.jira.rest.client.api.domain.Version;
import com.atlassian.jira.rest.client.internal.async.AsynchronousJiraRestClientFactory;

import core.JiraDataLoader;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.lambda.model.InvokeRequest;
import software.amazon.awssdk.services.lambda.model.InvokeResponse;
import utils.CertUtil;

/**
 * Helper class responsible for fetching various issue types from JIRA,
 * processing them, and invoking AWS Lambda functions to load the data into a database.
 * It handles pagination for JIRA API search results.
 */
public class JiraIssuesLoader extends JiraDataLoader {
	private static final Logger logger = LogManager.getLogger(JiraIssuesLoader.class);

	/**
     * Creates and returns a JIRA REST client instance.
     * @param jiraUrl The URL of the JIRA instance.
     * @param username The username for authentication.
     * @param apiToken The API token or password for authentication.
     * @return An instance of {@link JiraRestClient}.
     * @throws URISyntaxException if the JIRA URL is malformed.
     */
	public static JiraRestClient getJiraRestClient(String jiraUrl, String username, String apiToken)
			throws URISyntaxException {
		URI jiraServerUri = new URI(jiraUrl);
		return new AsynchronousJiraRestClientFactory().createWithBasicHttpAuthentication(jiraServerUri, username,
				apiToken);
	}
	
	/**
     * Fetches JIRA defects based on a JQL query and sends them to a Lambda function for processing.
     * @param jiraClient The JIRA REST client.
     * @param jqlQuery The JQL query to find defect issues.
     * @param lambdaLoader The name of the AWS Lambda function to invoke.
     */
	public static void loadJiraDefects(JiraRestClient jiraClient, String jqlQuery, String lambdaLoader) {
	    int startAt = 0;
	    int maxResults = 50;
	    boolean hasMoreResults = true;

	    while (hasMoreResults) {
	        try {
	            SearchResult searchResult = jiraClient.getSearchClient().searchJql(jqlQuery, maxResults, startAt, null)
	                    .claim();

	            Iterable<Issue> issues = searchResult.getIssues();
	            if (!issues.iterator().hasNext())
	                break;

	            JSONArray payloadArray = new JSONArray();
	            for (Issue issue : issues) {
	                JSONObject json = new JSONObject();
	                json.put("issue_key", issue.getKey());
		    	//json.put("fix_version", issue.getFixVersions().toString());
	                json.put("fix_version", getVersionName(issue));
	                json.put("summary", issue.getSummary());
	                json.put("priority", issue.getPriority().getName());
	                json.put("status", issue.getStatus().getName());
	                json.put("creation_date", issue.getCreationDate().toString());
	                json.put("reported_by", issue.getReporter() != null ? issue.getReporter().getName() : "");
	                json.put("description", issue.getDescription() != null ? issue.getDescription() : "");
	                json.put("assignee", issue.getAssignee() != null ? issue.getAssignee().getName() : "");	  
	                
	                Object assignedTeam = issue.getFieldByName("Assigned Team") != null ? 
	                    issue.getFieldByName("Assigned Team").getValue() : null;
	                String assignedTeamValue=getIssueValue(assignedTeam);
	                json.put("assigned_team", assignedTeamValue);
	                
	                payloadArray.put(json);
	            }

	            InvokeRequest invokeRequest = InvokeRequest.builder().functionName(lambdaLoader)
	                    .payload(SdkBytes.fromUtf8String(payloadArray.toString())).build();

	            InvokeResponse invokeResponse = lambdaClient.invoke(invokeRequest);
	            // checking response and log any issues
	            String responseBody = invokeResponse.payload().asUtf8String();
	            System.out.println("Lambda response: " + responseBody);

	            if (invokeResponse.statusCode() != 200) {
	                System.err.println("Lambda invocation failed with status code: " + invokeResponse.statusCode());
	                System.err.println("Response payload: " + responseBody);
	            }

	            startAt += maxResults;
	            if (searchResult.getTotal() <= startAt)
	                hasMoreResults = false;

	        } catch (Exception e) {
	            System.err.println("Error loading issues: " + e.getMessage());
	            break;
	        }
	    }

	    lambdaClient.close();
	}

	/**
     * Fetches JIRA Test Plans based on a JQL query and sends them to a Lambda function for processing.
     * @param jiraClient The JIRA REST client.
     * @param jqlQuery The JQL query to find Test Plan issues.
     * @param lambdaLoader The name of the AWS Lambda function to invoke.
     */
	public static void loadJiraTestPlans(JiraRestClient jiraClient, String jqlQuery, String lambdaLoader) {
		int startAt = 0;
		int maxResults = 50;
		boolean hasMoreResults = true;

		while (hasMoreResults) {
			try {
				SearchResult searchResult = jiraClient.getSearchClient().searchJql(jqlQuery, maxResults, startAt, null)
						.claim();

				Iterable<Issue> issues = searchResult.getIssues();
				if (!issues.iterator().hasNext())
					break;

				JSONArray payloadArray = new JSONArray();
				for (Issue issue : issues) {
					JSONObject json = new JSONObject();
					json.put("issue_key", issue.getKey());
					json.put("summary", issue.getSummary());
					json.put("status", issue.getStatus().getName());
					json.put("fix_version", getVersionName(issue));

					Map<String, Integer> result = getStatusSummary(issue.getKey());
					json.put("total_tests", result.get("TotalKeys").toString());
					json.put("total_pass", result.get("PASS").toString());
					json.put("total_fail", result.get("FAIL").toString());
					
					payloadArray.put(json);
				}

				InvokeRequest invokeRequest = InvokeRequest.builder().functionName(lambdaLoader)
						.payload(SdkBytes.fromUtf8String(payloadArray.toString())).build();

				InvokeResponse invokeResponse = lambdaClient.invoke(invokeRequest);
				// checking response and log any issues
				String responseBody = invokeResponse.payload().asUtf8String();
				System.out.println("Lambda response: " + responseBody);

				if (invokeResponse.statusCode() != 200) {
					System.err.println("Lambda invocation failed with status code: " + invokeResponse.statusCode());
					System.err.println("Response payload: " + responseBody);
				}

				startAt += maxResults;
				if (searchResult.getTotal() <= startAt)
					hasMoreResults = false;

			} catch (Exception e) {
				System.err.println("Error loading test plans: " + e.getMessage());
				break;
			}
		}

		lambdaClient.close();
	}
	
	/**
     * Fetches JIRA Epics based on a JQL query and sends them to a Lambda function for processing.
     * @param jiraClient The JIRA REST client.
     * @param jqlQuery The JQL query to find Epic issues.
     * @param lambdaLoader The name of the AWS Lambda function to invoke.
     */
	public static void loadJiraEpics(JiraRestClient jiraClient, String jqlQuery, String lambdaLoader) {
	    int startAt = 0;
	    int maxResults = 50;
	    boolean hasMoreResults = true;

	    while (hasMoreResults) {
	        try {
	            SearchResult searchResult = jiraClient.getSearchClient().searchJql(jqlQuery, maxResults, startAt, null)
	                    .claim();

	            Iterable<Issue> issues = searchResult.getIssues();
	            if (!issues.iterator().hasNext())
	                break;

	            JSONArray payloadArray = new JSONArray();
	            for (Issue issue : issues) {
	                JSONObject json = new JSONObject();
	                json.put("issue_key", issue.getKey());
	                json.put("summary", issue.getSummary());
	                json.put("fix_version", getVersionName(issue));
	                
	                payloadArray.put(json);
	            }

	            InvokeRequest invokeRequest = InvokeRequest.builder().functionName(lambdaLoader)
	                    .payload(SdkBytes.fromUtf8String(payloadArray.toString())).build();

	            InvokeResponse invokeResponse = lambdaClient.invoke(invokeRequest);
	            String responseBody = invokeResponse.payload().asUtf8String();
	            System.out.println("Lambda response: " + responseBody);

	            if (invokeResponse.statusCode() != 200) {
	                System.err.println("Lambda invocation failed with status code: " + invokeResponse.statusCode());
	                System.err.println("Response payload: " + responseBody);
	            }

	            startAt += maxResults;
	            if (searchResult.getTotal() <= startAt)
	                hasMoreResults = false;

	        } catch (Exception e) {
	            System.err.println("Error loading epics: " + e.getMessage());
	            break;
	        }
	    }

	    lambdaClient.close();
	}

	/**
     * Fetches JIRA Test Executions based on a JQL query and sends them to a Lambda function for processing.
     * @param jiraClient The JIRA REST client.
     * @param jqlQuery The JQL query to find Test Execution issues.
     * @param lambdaLoader The name of the AWS Lambda function to invoke.
     */
	public static void loadJiraTestExecutions(JiraRestClient jiraClient, String jqlQuery, String lambdaLoader) {
	    int startAt = 0;
	    int maxResults = 50;
	    boolean hasMoreResults = true;

	    while (hasMoreResults) {
	        try {
	            SearchResult searchResult = jiraClient.getSearchClient().searchJql(jqlQuery, maxResults, startAt, null)
	                    .claim();

	            Iterable<Issue> issues = searchResult.getIssues();
	            if (!issues.iterator().hasNext())
	                break;

	            JSONArray payloadArray = new JSONArray();
	            for (Issue issue : issues) {
	                JSONObject json = new JSONObject();
	                json.put("issue_key", issue.getKey());
	                json.put("summary", issue.getSummary());
	                json.put("fix_version", getVersionName(issue));
	                
	                payloadArray.put(json);
	            }

	            InvokeRequest invokeRequest = InvokeRequest.builder().functionName(lambdaLoader)
	                    .payload(SdkBytes.fromUtf8String(payloadArray.toString())).build();

	            InvokeResponse invokeResponse = lambdaClient.invoke(invokeRequest);
	            String responseBody = invokeResponse.payload().asUtf8String();
	            System.out.println("Lambda response: " + responseBody);

	            if (invokeResponse.statusCode() != 200) {
	                System.err.println("Lambda invocation failed with status code: " + invokeResponse.statusCode());
	                System.err.println("Response payload: " + responseBody);
	            }

	            startAt += maxResults;
	            if (searchResult.getTotal() <= startAt)
	                hasMoreResults = false;

	        } catch (Exception e) {
	            System.err.println("Error loading test executions: " + e.getMessage());
	            break;
	        }
	    }

	    lambdaClient.close();
	}

	/**
     * Fetches JIRA Tests based on a JQL query and sends them to a Lambda function for processing.
     * @param jiraClient The JIRA REST client.
     * @param jqlQuery The JQL query to find Test issues.
     * @param lambdaLoader The name of the AWS Lambda function to invoke.
     */
	public static void loadJiraTests(JiraRestClient jiraClient, String jqlQuery, String lambdaLoader) {
	    int startAt = 0;
	    int maxResults = 50;
	    boolean hasMoreResults = true;

	    while (hasMoreResults) {
	        try {
	            SearchResult searchResult = jiraClient.getSearchClient().searchJql(jqlQuery, maxResults, startAt, null)
	                    .claim();

	            Iterable<Issue> issues = searchResult.getIssues();
	            if (!issues.iterator().hasNext())
	                break;

	            JSONArray payloadArray = new JSONArray();
	            for (Issue issue : issues) {
	                JSONObject json = new JSONObject();
	                json.put("issue_key", issue.getKey());
	                json.put("summary", issue.getSummary());
	                
	                // Get Test Type custom field
	                Object testType = issue.getFieldByName("Test Type") != null ? 
	                    issue.getFieldByName("Test Type").getValue() : null;
	                String testTypeValue = getIssueValue(testType);
	                json.put("test_type", testTypeValue);
	                
	                payloadArray.put(json);
	            }

	            InvokeRequest invokeRequest = InvokeRequest.builder().functionName(lambdaLoader)
	                    .payload(SdkBytes.fromUtf8String(payloadArray.toString())).build();

	            InvokeResponse invokeResponse = lambdaClient.invoke(invokeRequest);
	            String responseBody = invokeResponse.payload().asUtf8String();
	            System.out.println("Lambda response: " + responseBody);

	            if (invokeResponse.statusCode() != 200) {
	                System.err.println("Lambda invocation failed with status code: " + invokeResponse.statusCode());
	                System.err.println("Response payload: " + responseBody);
	            }

	            startAt += maxResults;
	            if (searchResult.getTotal() <= startAt)
	                hasMoreResults = false;

	        } catch (Exception e) {
	            System.err.println("Error loading tests: " + e.getMessage());
	            break;
	        }
	    }

	    lambdaClient.close();
	}
	
	//************helper methods **********************

	/**
     * Extracts and concatenates the names of fix versions from a JIRA issue.
     * @param issue The JIRA issue.
     * @return A comma-separated string of fix version names.
     */
	private static String getVersionName(Issue issue) {
		List<String> versionNames = new ArrayList<>();
		for (Version version : issue.getFixVersions()) {
			versionNames.add(version.getName());
		}
		return String.join(", ", versionNames);
	}
	
	/**
     * Extracts the value from a JIRA custom field, which might be a JSONObject or a String.
     * @param obj The custom field value object.
     * @return The string representation of the custom field's value.
     */
	private static String getIssueValue(Object obj) {
		String assignedTeamValue = "";
		if (obj != null) {
		    try {
		        // If JSONObject, extract the "value" field
		        if (obj instanceof JSONObject) {
		            JSONObject jsonObj = (JSONObject) obj;
		            assignedTeamValue = jsonObj.optString("value", "");
		        } else {
		            // parse as JSON string if it's returned as string
		            JSONObject jsonObj = new JSONObject(obj.toString());
		            assignedTeamValue = jsonObj.optString("value", "");
		        }
		    } catch (Exception e) {
		        assignedTeamValue = obj.toString();
		    }
		}
		return assignedTeamValue;
	}

	/**
     * Retrieves the test execution status summary (total, pass, fail) for a given JIRA Test Plan.
     * This method makes a direct REST API call to a specific JIRA endpoint.
     * @param issueKey The key of the Test Plan issue.
     * @return A map containing the counts of total tests, passed tests, and failed tests.
     * @throws Exception if there is an error during the API call or JSON parsing.
     */
	private static Map<String, Integer> getStatusSummary(String issueKey) throws Exception {
		logger.info("IssueKey:" + issueKey);
		String apiUrl = "https://jira.dummyurl.com/rest/raven/1.0/api/testplan/" + issueKey + "/test";
		String updatedAuthorizationHeader = "Bearer " + JIRA_TOKEN;
		CertUtil.doTrustToCertificates(); // call method to handle ssl cert issue
		URL url = new URL(apiUrl);
		HttpURLConnection connection = (HttpURLConnection) url.openConnection();
		connection.setRequestMethod("GET");
		connection.setRequestProperty("Accept", "application/json");
		connection.setRequestProperty("Authorization", updatedAuthorizationHeader);

		BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));

		String inputLine;
		StringBuffer responseBody = new StringBuffer();

		while ((inputLine = in.readLine()) != null) {
			responseBody.append(inputLine);
		}
		in.close();

		logger.info("URL:" + apiUrl);
		logger.info("getLinkedIssueDetails completed successfully");

		String responseString = responseBody.toString();
		int stsCode = connection.getResponseCode();

		logger.info("Status Code: " + stsCode);

		JSONArray jsonArray = new JSONArray(responseString);

		int totalKeys = jsonArray.length();
		int passCount = 0;
		int failCount = 0;

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject obj = jsonArray.getJSONObject(i);
			String status = obj.optString("latestStatus", "").toUpperCase();

			if ("PASS".equals(status)) {
				passCount++;
			} else if ("FAIL".equals(status)) {
				failCount++;
			}
		}

		Map<String, Integer> summary = new HashMap<>();
		summary.put("TotalKeys", totalKeys);
		summary.put("PASS", passCount);
		summary.put("FAIL", failCount);
		logger.info("TotalKeys:" + totalKeys);
		logger.info("PASS:" + passCount);
		logger.info("FAIL:" + failCount);

		return summary;
	}

}//end class