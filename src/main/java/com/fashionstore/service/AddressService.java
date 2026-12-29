
package com.fashionstore.service;

import com.fashionstore.dao.AddressDAO;
import com.fashionstore.dao.CustomerDAO;
import com.fashionstore.model.Address;
import com.fashionstore.model.Customer;
import com.fashionstore.util.TransactionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class AddressService {

    private final TransactionManager transactionManager;
    private final AddressDAO addressDAO = new AddressDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();

    public AddressService(TransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    public List<Address> getAddresses(long customerId) {
        return transactionManager.inTransaction(c -> {
            requireCustomer(c, customerId);
            return addressDAO.findByCustomerId(c, customerId);
        });
    }

    public Address getAddress(long customerId, long addressId) {
        return transactionManager.inTransaction(c -> {
            requireCustomer(c, customerId);

            Address address = addressDAO.findById(c, addressId, customerId);

            if (address == null) {
                throw new IllegalArgumentException("Không tìm thấy địa chỉ");
            }

            return address;
        });
    }

    public long addAddress(long customerId, Address address) {
        validateAddress(address);
        address.setCustomerId(customerId);

        return transactionManager.inTransaction(c -> {
            requireCustomerForUpdate(c, customerId);

            if (addressDAO.findByCustomerId(c, customerId).isEmpty()) {
                address.setDefault(true);
            }

            if (address.isDefault()) {
                addressDAO.clearDefault(c, customerId);
            }

            return addressDAO.insert(c, address);
        });
    }

    public void updateAddress(long customerId, Address address) {
        validateAddress(address);
        address.setCustomerId(customerId);

        transactionManager.inTransaction(c -> {
            requireCustomerForUpdate(c, customerId);

            if (addressDAO.findById(c, address.getId(), customerId) == null) {
                throw new IllegalArgumentException("Không tìm thấy địa chỉ");
            }

            if (address.isDefault()) {
                addressDAO.clearDefault(c, customerId);
            }

            if (!addressDAO.update(c, address)) {
                throw new IllegalStateException("Cannot update address");
            }

            return null;
        });
    }

    public void deleteAddress(long customerId, long addressId) {
        transactionManager.inTransaction(c -> {
            requireCustomerForUpdate(c, customerId);

            if (!addressDAO.delete(c, addressId, customerId)) {
                throw new IllegalArgumentException("Không tìm thấy địa chỉ");
            }

            return null;
        });
    }

    public void setDefaultAddress(long customerId, long addressId) {
        transactionManager.inTransaction(c -> {
            requireCustomerForUpdate(c, customerId);

            Address address = addressDAO.findById(c, addressId, customerId);

            if (address == null) {
                throw new IllegalArgumentException("Không tìm thấy địa chỉ");
            }

            addressDAO.clearDefault(c, customerId);
            address.setDefault(true);

            if (!addressDAO.update(c, address)) {
                throw new IllegalStateException("Cannot set default address");
            }

            return null;
        });
    }

    private void requireCustomer(Connection c, long customerId) throws SQLException {
        Customer customer = customerDAO.findById(c, customerId);

        if (customer == null || !customer.isActive()) {
            throw new IllegalArgumentException("Không tìm thấy khách hàng hoặc tài khoản đã khóa");
        }
    }

    private void requireCustomerForUpdate(Connection c, long customerId) throws SQLException {
        if (!customerDAO.lockActiveCustomer(c, customerId)) {
            throw new IllegalArgumentException("Không tìm thấy khách hàng hoặc tài khoản đã khóa");
        }
    }

    private void validateAddress(Address address) {
        if (address == null) {
            throw new IllegalArgumentException("Cần nhập địa chỉ");
        }

        address.setStreet(AccountValidation.required(address.getStreet(),255,"Số nhà, đường"));
        address.setWard(AccountValidation.required(address.getWard(),100,"Phường, xã"));
        address.setCity(AccountValidation.required(address.getCity(),100,"Tỉnh, thành phố"));
        address.setDistrict(AccountValidation.optional(address.getDistrict(),100,"Quận, huyện"));
        // Checkout ghép 4 phần bằng ", " và chỉ nhận tối đa 500 ký tự, nên chặn ngay từ đây.
        String district = address.getDistrict();
        int joined = address.getStreet().length() + address.getWard().length() + address.getCity().length() + 4
                + (district == null || district.isBlank() ? 0 : district.length() + 2);
        if (joined > 500) throw new IllegalArgumentException("Địa chỉ quá dài (tối đa 500 ký tự)");
    }
}
