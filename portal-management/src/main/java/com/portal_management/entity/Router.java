package com.portal_management.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "routers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Router {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String host;

    @Column(nullable = false)
    private Integer apiPort;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    private String location;
}
