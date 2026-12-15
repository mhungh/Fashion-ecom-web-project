package com.fashionstore.dao;

import com.fashionstore.model.Address;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AddressDAO {

    public long insert(Connection c, Address address)
            throws SQLException {

        String sql = """
                INSERT INTO addresses
                (customer_id, street, ward, district, city, is_default)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING id
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, address.getCustomerId());
            ps.setString(2, address.getStreet());
            ps.setString(3, address.getWard());
            ps.setString(4, address.getDistrict());
            ps.setString(5, address.getCity());
            ps.setBoolean(6, address.isDefault());

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getLong("id");
                }

                throw new SQLException("Cannot create address");
            }
        }
    }

    public Address findById(Connection c, long id,
                            long customerId)
            throws SQLException {

        String sql = """
                SELECT * FROM addresses
                WHERE id = ? AND customer_id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, id);
            ps.setLong(2, customerId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return map(rs);
                }

                return null;
            }
        }
    }

    public List<Address> findByCustomerId(
            Connection c, long customerId)
            throws SQLException {

        String sql = """
                SELECT * FROM addresses
                WHERE customer_id = ?
                ORDER BY is_default DESC, id
                """;

        List<Address> addresses = new ArrayList<>();

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, customerId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    addresses.add(map(rs));
                }
            }
        }

        return addresses;
    }

    public boolean update(Connection c, Address address)
            throws SQLException {

        String sql = """
                UPDATE addresses
                SET street = ?, ward = ?, district = ?,
                    city = ?, is_default = ?
                WHERE id = ? AND customer_id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, address.getStreet());
            ps.setString(2, address.getWard());
            ps.setString(3, address.getDistrict());
            ps.setString(4, address.getCity());
            ps.setBoolean(5, address.isDefault());
            ps.setLong(6, address.getId());
            ps.setLong(7, address.getCustomerId());

            return ps.executeUpdate() == 1;
        }
    }

    public boolean delete(Connection c, long id,
                          long customerId)
            throws SQLException {

        String sql = """
                DELETE FROM addresses
                WHERE id = ? AND customer_id = ?
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, id);
            ps.setLong(2, customerId);

            return ps.executeUpdate() == 1;
        }
    }

    public void clearDefault(Connection c, long customerId)
            throws SQLException {

        String sql = """
                UPDATE addresses
                SET is_default = FALSE
                WHERE customer_id = ?
                  AND is_default = TRUE
                """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, customerId);
            ps.executeUpdate();
        }
    }

    private Address map(ResultSet rs) throws SQLException {

        Address address = new Address();

        address.setId(rs.getLong("id"));
        address.setCustomerId(rs.getLong("customer_id"));
        address.setStreet(rs.getString("street"));
        address.setWard(rs.getString("ward"));
        address.setDistrict(rs.getString("district"));
        address.setCity(rs.getString("city"));
        address.setDefault(rs.getBoolean("is_default"));

        return address;
    }
}
