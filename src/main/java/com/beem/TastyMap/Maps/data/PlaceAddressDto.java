package com.beem.TastyMap.maps.data;

import com.beem.TastyMap.maps.entity.PlaceAddressEmbeddable;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PlaceAddressDto {

    private String countryCode;
    private String country;
    private String city;
    private String district;
    private String neighborhood;
    private String street;
    private String streetNumber;
    private String postalCode;

    public PlaceAddressDto() {
    }

    public static PlaceAddressDto fromEmbeddable(PlaceAddressEmbeddable embeddable) {
        if (embeddable == null) {
            return null;
        }
        PlaceAddressDto dto = new PlaceAddressDto();
        dto.setCountryCode(embeddable.getCountryCode());
        dto.setCountry(embeddable.getCountry());
        dto.setCity(embeddable.getCity());
        dto.setDistrict(embeddable.getDistrict());
        dto.setNeighborhood(embeddable.getNeighborhood());
        dto.setStreet(embeddable.getStreet());
        dto.setStreetNumber(embeddable.getStreetNumber());
        dto.setPostalCode(embeddable.getPostalCode());
        return dto;
    }

    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getNeighborhood() { return neighborhood; }
    public void setNeighborhood(String neighborhood) { this.neighborhood = neighborhood; }

    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }

    public String getStreetNumber() { return streetNumber; }
    public void setStreetNumber(String streetNumber) { this.streetNumber = streetNumber; }

    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }
}