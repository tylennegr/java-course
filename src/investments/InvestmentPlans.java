package investments;

import db.Database;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class InvestmentPlans {
    private static final MathContext PRECISION = new MathContext(20, RoundingMode.HALF_UP);

    public record Plan(long id, BigDecimal capital, BigDecimal contribution, int months,
                       BigDecimal returnRate, BigDecimal inflationRate, BigDecimal nominal,
                       BigDecimal real) {
    }

    public Plan calculate(BigDecimal capital, BigDecimal contribution, int months,
                          BigDecimal returnRate, BigDecimal inflationRate) {
        if (capital == null || contribution == null || returnRate == null || inflationRate == null
                || capital.signum() < 0 || contribution.signum() < 0 || months < 1 || months > 1200
                || returnRate.compareTo(BigDecimal.valueOf(-100)) <= 0
                || inflationRate.compareTo(BigDecimal.valueOf(-100)) <= 0
                || returnRate.compareTo(BigDecimal.valueOf(100)) > 0
                || inflationRate.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Проверьте суммы, срок и годовые ставки в процентах");
        }
        BigDecimal monthlyReturn = BigDecimal.ONE.add(returnRate.divide(BigDecimal.valueOf(1200), PRECISION));
        BigDecimal monthlyInflation = BigDecimal.ONE.add(inflationRate.divide(BigDecimal.valueOf(1200), PRECISION));
        BigDecimal nominal = capital;
        for (int month = 0; month < months; month++) {
            nominal = nominal.multiply(monthlyReturn, PRECISION).add(contribution, PRECISION);
        }
        BigDecimal real = nominal.divide(monthlyInflation.pow(months, PRECISION), PRECISION);
        return new Plan(0, capital, contribution, months, returnRate, inflationRate,
                nominal.setScale(2, RoundingMode.HALF_UP), real.setScale(2, RoundingMode.HALF_UP));
    }

    public long save(long userId, Plan plan) throws SQLException {
        String sql = "INSERT INTO investment_plans(user_id, initial_capital, monthly_contribution, months, "
                + "annual_return_rate, annual_inflation_rate, nominal_result, real_result) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, userId);
            statement.setBigDecimal(2, plan.capital());
            statement.setBigDecimal(3, plan.contribution());
            statement.setInt(4, plan.months());
            statement.setBigDecimal(5, plan.returnRate());
            statement.setBigDecimal(6, plan.inflationRate());
            statement.setBigDecimal(7, plan.nominal());
            statement.setBigDecimal(8, plan.real());
            statement.executeUpdate();
            return Database.generatedId(statement);
        }
    }

    public List<Plan> plans(long userId) throws SQLException {
        String sql = "SELECT id, initial_capital, monthly_contribution, months, annual_return_rate, "
                + "annual_inflation_rate, nominal_result, real_result "
                + "FROM investment_plans WHERE user_id = ? ORDER BY id DESC";
        List<Plan> plans = new ArrayList<>();
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    plans.add(new Plan(result.getLong("id"), result.getBigDecimal("initial_capital"),
                            result.getBigDecimal("monthly_contribution"), result.getInt("months"),
                            result.getBigDecimal("annual_return_rate"),
                            result.getBigDecimal("annual_inflation_rate"),
                            result.getBigDecimal("nominal_result"), result.getBigDecimal("real_result")));
                }
            }
        }
        return plans;
    }
}
