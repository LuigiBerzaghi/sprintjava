package com.mottu.trackyard.service;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class RelatorioService {

    private final JdbcTemplate jdbcTemplate;

    public RelatorioService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<String> executarRelatorios() {
        return jdbcTemplate.execute((ConnectionCallback<List<String>>) connection -> {
            try (CallableStatement enableOutput = connection.prepareCall("{ call dbms_output.enable(?) }")) {
                enableOutput.setInt(1, 1_000_000);
                enableOutput.execute();
            }

            try (CallableStatement callableStatement = connection.prepareCall("{ call pkg_sprint4.executar_relatorios }")) {
                callableStatement.execute();
            }

            List<String> outputLines = new ArrayList<>();
            try (CallableStatement getLine = connection.prepareCall("{ call dbms_output.get_line(?, ?) }")) {
                getLine.registerOutParameter(1, Types.VARCHAR);
                getLine.registerOutParameter(2, Types.INTEGER);

                while (true) {
                    getLine.execute();
                    int status = getLine.getInt(2);
                    if (status != 0) {
                        break; // 1 = no more lines, 2 = buffer empty
                    }
                    String line = getLine.getString(1);
                    if (line != null && !line.isBlank()) {
                        outputLines.add(line);
                    }
                }
            } finally {
                try (CallableStatement disableOutput = connection.prepareCall("{ call dbms_output.disable() }")) {
                    disableOutput.execute();
                }
            }

            return outputLines;
        });
    }

    public String getMotoJson(String idMoto) {
        return jdbcTemplate.execute((ConnectionCallback<String>) connection -> {
            try (CallableStatement callableStatement = createCallableFunction(connection,
                    "{ ? = call pkg_sprint4.get_moto_json(?) }")) {
                callableStatement.registerOutParameter(1, Types.CLOB);
                callableStatement.setString(2, idMoto);
                callableStatement.execute();

                Clob clob = callableStatement.getClob(1);
                return clobToString(clob);
            }
        });
    }

    public String validarPlacaValor(String placa, double valor) {
        return jdbcTemplate.execute((ConnectionCallback<String>) connection -> {
            try (CallableStatement callableStatement = createCallableFunction(connection,
                    "{ ? = call pkg_sprint4.validar_placa_valor(?, ?) }")) {
                callableStatement.registerOutParameter(1, Types.VARCHAR);
                callableStatement.setString(2, placa);
                callableStatement.setBigDecimal(3, BigDecimal.valueOf(valor));
                callableStatement.execute();
                return callableStatement.getString(1);
            }
        });
    }

    private CallableStatement createCallableFunction(Connection connection, String sql) throws SQLException {
        return connection.prepareCall(sql);
    }

    private String clobToString(Clob clob) throws SQLException {
        if (clob == null) {
            return null;
        }

        try (Reader reader = clob.getCharacterStream()) {
            StringBuilder stringBuilder = new StringBuilder();
            char[] buffer = new char[2048];
            int length;
            while ((length = reader.read(buffer)) != -1) {
                stringBuilder.append(buffer, 0, length);
            }
            return stringBuilder.toString();
        } catch (IOException exception) {
            throw new SQLException("Erro ao ler CLOB retornado pelo Oracle.", exception);
        }
    }
}
