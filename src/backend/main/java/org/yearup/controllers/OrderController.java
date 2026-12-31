package org.yearup.controllers;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.yearup.models.Order;
import org.yearup.service.OrderService;
import org.yearup.service.UserService;

import java.security.Principal;
import java.util.NoSuchElementException;

import static java.lang.IO.println;

@RestController
@RequestMapping("/orders")
@PreAuthorize("isAuthenticated()")
@CrossOrigin
@AllArgsConstructor
public class OrderController {

    OrderService orderService;

    UserService userService;

    @PostMapping
    public ResponseEntity<Order> getOrder(Principal principal) {
        int userId = userService.getIdByUsername(principal.getName());
        try {
            return new ResponseEntity<>(orderService.createOrder(userId), HttpStatus.CREATED);
        } catch (NoSuchElementException e) {
            // product does not exist in the database
            println(e.getMessage());
            return ResponseEntity.notFound().build();
        } catch (InstantiationException e) {
            // this will only happen if for some reason the user tries to check out with a cart that is empty
            return new ResponseEntity<>(HttpStatus.FAILED_DEPENDENCY);
        }
    }
}
