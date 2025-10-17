## Name
JIRA API Data Loader Synch Utility.

## Description
JIRA API Data Loader Synch Utility. This project is a pre-requisite to another main/parent project -AI(AWS Bedrock) Based Chat bot for Jira JIRAF[Jira Intelligent Response Analytics Framework]. Link to another parent project-JIRAF:https://github.com/MynkModi/AWS_JiraChatBot_JIRAF. It uses AWS Lambda functions and RDS DB to load Jira data. 

## Installation
This project is a java based application and can be run locally or deployed as a container.

Before running the application, ensure the following constants in `src/main/java/core/JiraDataLoader.java` are configured with your environment details:
- `JIRA_URL`: Your Jira instance URL.
- `JIRA_USERNAME`: Your Jira username.
- `JIRA_PASSWORD` or `JIRA_TOKEN`: Your Jira password or API token.
- `LAMBDA_*_LOADER`: The names of your deployed AWS Lambda functions.

Similarly, update the Python scripts for the Lambda functions (e.g., `src/main/resources/rdsReaderLambda.txt`) with your RDS database credentials.

## Usage
This utility is a command-line application that fetches data from Jira and loads it into an AWS RDS database via Lambda functions.Lambda functions(to load Jira data into RDS db) associated with this projects are added under resources folder.

1.  **Run the application** from your IDE or command line.
2.  You will be presented with a menu to select which Jira issue types to load. Select from different options to Load Jira entities Into Database:
3.  **Enter a number** corresponding to your choice.
4.  The application will query the Jira API, process the issues in batches, and invoke the appropriate AWS Lambda function to load the data into the corresponding RDS table.

## Database Tables
The project creates and populates five different tables in the `jeeradb` database on AWS RDS, one for each type of Jira issue it handles:
1.  **`jira_issues`**: Stores defect data.
2.  **`jira_test_plans`**: Stores test plan data, including execution summaries.
3.  **`jira_epics`**: Stores epic data.
4.  **`jira_test_executions`**: Stores test execution data.
5.  **`jira_tests`**: Stores test case data.

## Support
Reach out to modimayank@gmail.com for any queries.

## Roadmap
Future enhancements planned for JIRAF include:
- Integration with JIRA MCP (Mission Critical Platform) servers for enhanced enterprise support.
- Advanced analytics dashboards.
- Support for more complex, multi-turn conversational queries.

## License
This project is distributed under a custom proprietary license. The source code is shared for evaluation purposes for the AWS Global Hackathon 2025 only. Running, copying, modifying, or redistributing the code is strictly prohibited.

Please see the `LICENSE` file for full terms and conditions.
