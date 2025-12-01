package com.bajaj.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SqlSolutionService {

    public String getSqlSolution(String regNo) {
        log.info("Getting SQL solution for regNo: {}", regNo);

        String sqlQuery = """
                WITH high_paid_emps AS (
                  SELECT DISTINCT emp_id
                  FROM payments
                  WHERE amount > 70000
                ),
                emp_with_age AS (
                  SELECT
                    e.emp_id,
                    e.first_name,
                    e.last_name,
                    e.department AS department_id,
                    TIMESTAMPDIFF(YEAR, e.dob, CURDATE()) AS age_years
                  FROM employee e
                  JOIN high_paid_emps hpe ON e.emp_id = hpe.emp_id
                )
                SELECT
                  d.department_name,
                  ROUND(AVG(ewa.age_years), 2) AS average_age,
                  (
                    SELECT GROUP_CONCAT(name SEPARATOR ', ')
                    FROM (
                      SELECT CONCAT(e2.first_name, ' ', e2.last_name) AS name
                      FROM emp_with_age e2
                      WHERE e2.department_id = d.department_id
                      ORDER BY e2.first_name, e2.last_name
                      LIMIT 10
                    ) AS names_sub
                  ) AS employee_list
                FROM department d
                LEFT JOIN emp_with_age ewa ON ewa.department_id = d.department_id
                GROUP BY d.department_id, d.department_name
                ORDER BY d.department_id DESC;
                                """;

        log.info("SQL Query: {}", sqlQuery);
        return sqlQuery.trim();
    }
}
