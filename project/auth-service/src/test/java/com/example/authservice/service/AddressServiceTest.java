package com.example.authservice.service;

import com.example.authservice.dto.AddressRequest;
import com.example.authservice.dto.AddressResponse;
import com.example.authservice.model.Address;
import com.example.authservice.model.User;
import com.example.authservice.repository.AddressRepository;
import com.example.authservice.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class AddressServiceTest {

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AddressService addressService;

    @Test
    public void testAddAddress() {
        AddressRequest request = new AddressRequest("Street", "City", "State", "12345", "Country");
        User user = User.builder().username("testuser").build();

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        addressService.addAddress(request, "testuser");

        verify(addressRepository, times(1)).save(any(Address.class));
    }

    @Test
    public void testGetAddresses() {
        Address address = Address.builder().id(1L).street("Street").city("City").state("State").postalCode("12345").country("Country").build();
        when(addressRepository.findByUserUsername("testuser")).thenReturn(Collections.singletonList(address));

        List<AddressResponse> responses = addressService.getAddresses("testuser");
        assertEquals(1, responses.size());
        assertEquals("Street", responses.get(0).getStreet());
    }
    @Test
    public void testEditAddress() {
        AddressRequest request = new AddressRequest("New Street", "New City", "New State", "54321", "New Country");

        User user = User.builder().id(1L).username("testuser").build();
        Address existingAddress = Address.builder()
                .id(1L)
                .street("Old Street")
                .city("Old City")
                .state("Old State")
                .postalCode("12345")
                .country("Old Country")
                .user(user)
                .build();

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(addressRepository.findById(1L)).thenReturn(Optional.of(existingAddress));

        addressService.editAddress(request, "testuser", 1L);

        assertEquals("New Street", existingAddress.getStreet());
        assertEquals("New City", existingAddress.getCity());
        assertEquals("New State", existingAddress.getState());
        assertEquals("54321", existingAddress.getPostalCode());
        assertEquals("New Country", existingAddress.getCountry());

        verify(addressRepository).save(existingAddress);
    }
}
