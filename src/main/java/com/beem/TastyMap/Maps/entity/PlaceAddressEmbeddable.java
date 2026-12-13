package com.beem.TastyMap.maps.entity;

import com.beem.TastyMap.maps.data.google.GoogleAddressComponentDto;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.hibernate.search.engine.backend.types.Projectable;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.FullTextField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.GenericField;

import java.util.List;
import java.util.Objects;

@Embeddable
public class PlaceAddressEmbeddable {

    @GenericField(projectable = Projectable.YES)
    @Column(name = "country_code", length = 2)
    private String countryCode;

    @GenericField(projectable = Projectable.YES)
    @Column(name = "country", length = 100)
    private String country;

    @FullTextField(projectable = Projectable.YES)
    @Column(name = "city", length = 100)
    private String city;

    @FullTextField(projectable = Projectable.YES)
    @Column(name = "district", length = 100)
    private String district;

    @FullTextField(projectable = Projectable.YES)
    @Column(name = "neighborhood", length = 150)
    private String neighborhood;

    @Column(name = "street", length = 200)
    private String street;

    @Column(name = "street_number", length = 30)
    private String streetNumber;

    @Column(name = "postal_code", length = 20)
    private String postalCode;

    public PlaceAddressEmbeddable() {
    }

    public static PlaceAddressEmbeddable fromAddressComponents(List<GoogleAddressComponentDto> components) {
        if (components == null || components.isEmpty()) {
            return null;
        }

        PlaceAddressEmbeddable address = new PlaceAddressEmbeddable();
        address.countryCode = findFirst(components, true, "country");
        address.country = findFirst(components, false, "country");
        address.city = findFirst(components, false, "administrative_area_level_1", "locality");

        String district = findFirst(components, false, "administrative_area_level_2", "locality", "sublocality_level_1");
        if (address.city != null && address.city.equalsIgnoreCase(district)) {
            district = findFirst(components, false, "sublocality_level_1", "sublocality");
        }
        address.district = district;

        address.neighborhood = findFirst(
                components,
                false,
                "administrative_area_level_4",
                "neighborhood",
                "sublocality_level_1",
                "administrative_area_level_3"
        );
        address.street = findFirst(components, false, "route");
        address.streetNumber = findFirst(components, false, "street_number");
        address.postalCode = findFirst(components, false, "postal_code");

        return address;
    }

    private static String findFirst(
            List<GoogleAddressComponentDto> components,
            boolean useShortName,
            String... prioritizedTypes
    ) {
        for (String targetType : prioritizedTypes) {
            for (GoogleAddressComponentDto component : components) {
                if (component.getTypes() != null && component.getTypes().contains(targetType)) {
                    String value = useShortName ? component.getShortName() : component.getLongName();
                    if (value != null && !value.isBlank()) {
                        return value.trim();
                    }
                }
            }
        }
        return null;
    }

    public boolean isEmpty() {
        return (countryCode == null || countryCode.isBlank())
                && (city == null || city.isBlank())
                && (district == null || district.isBlank());
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getNeighborhood() {
        return neighborhood;
    }

    public void setNeighborhood(String neighborhood) {
        this.neighborhood = neighborhood;
    }

    public String getStreet() {
        return street;
    }

    public void setStreet(String street) {
        this.street = street;
    }

    public String getStreetNumber() {
        return streetNumber;
    }

    public void setStreetNumber(String streetNumber) {
        this.streetNumber = streetNumber;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlaceAddressEmbeddable that)) return false;
        return Objects.equals(countryCode, that.countryCode)
                && Objects.equals(country, that.country)
                && Objects.equals(city, that.city)
                && Objects.equals(district, that.district)
                && Objects.equals(neighborhood, that.neighborhood)
                && Objects.equals(street, that.street)
                && Objects.equals(streetNumber, that.streetNumber)
                && Objects.equals(postalCode, that.postalCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(countryCode, country, city, district, neighborhood, street, streetNumber, postalCode);
    }
}