
package com.fashionstore.controller.customer;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.model.Address;
import com.fashionstore.service.AddressService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.List;

@WebServlet("/customer/address")
public class AddressServlet extends HttpServlet {

    private AddressService addressService;

    @Override
    public void init() throws ServletException {
        addressService = new AddressService(ServletSupport.transactionManager(getServletContext()));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        long customerId = AuthServletSupport.getCustomerId(request);

        if (customerId == 0) {
            ServletSupport.text(response, 401, "Authentication required");
            return;
        }

        try {
            List<Address> addresses = addressService.getAddresses(customerId);
            StringBuilder result = new StringBuilder();

            for (Address address : addresses) {
                result.append(address.getId()).append(" | ")
                        .append(address.getStreet()).append(", ")
                        .append(address.getWard()).append(", ")
                        .append(address.getCity()).append(" | Default: ")
                        .append(address.isDefault()).append("\n");
            }

            ServletSupport.text(response, 200, result.toString());
        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 400, e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        long customerId = AuthServletSupport.getCustomerId(request);

        if (customerId == 0) {
            ServletSupport.text(response, 401, "Authentication required");
            return;
        }

        if (!AuthServletSupport.validCsrf(request)) {
            ServletSupport.text(response, 403, "Invalid CSRF token");
            return;
        }

        String action = request.getParameter("action");

        try {
            if ("add".equals(action)) {
                Address address = readAddress(request);
                addressService.addAddress(customerId, address);
            } else if ("update".equals(action)) {
                Address address = readAddress(request);
                address.setId(ServletSupport.positiveLong(request, "id"));
                addressService.updateAddress(customerId, address);
            } else if ("delete".equals(action)) {
                long id = ServletSupport.positiveLong(request, "id");
                addressService.deleteAddress(customerId, id);
            } else if ("setDefault".equals(action)) {
                long id = ServletSupport.positiveLong(request, "id");
                addressService.setDefaultAddress(customerId, id);
            } else {
                throw new IllegalArgumentException("Invalid action");
            }

            ServletSupport.text(response, 200, "Address operation successful");
        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 400, e.getMessage());
        }
    }

    private Address readAddress(HttpServletRequest request) {
        Address address = new Address();

        address.setStreet(request.getParameter("street"));
        address.setWard(request.getParameter("ward"));
        address.setDistrict(request.getParameter("district"));
        address.setCity(request.getParameter("city"));
        address.setDefault("true".equals(request.getParameter("isDefault")));

        return address;
    }
}
