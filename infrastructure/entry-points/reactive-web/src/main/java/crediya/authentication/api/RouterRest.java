package crediya.authentication.api;

import crediya.authentication.api.auth.AuthenticationHandler;
import crediya.authentication.api.auth.dto.AuthenticationRequest;
import crediya.authentication.api.auth.dto.AuthenticationResponse;
import crediya.authentication.api.config.RoutePathsConfig;
import crediya.authentication.api.auth.dto.AuthorizationRequest;
import crediya.authentication.api.auth.dto.AuthorizationResponse;
import crediya.authentication.api.dto.UserCreateRequest;
import crediya.authentication.api.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.*;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
@RequiredArgsConstructor
public class RouterRest {

    private final RoutePathsConfig routePaths;
    private final Handler userHandler;
    private final AuthenticationHandler authenticationHandler;

    @Bean
    @RouterOperations({
            @RouterOperation(
                    path = "/api/v1/login",
                    method = RequestMethod.POST,
                    operation = @Operation(
                            operationId = "login",
                            summary = "User authentication",
                            description = "Authenticates a user with email and password, returns JWT token",
                            requestBody = @RequestBody(
                                    description = "Login credentials",
                                    required = true,
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = AuthenticationRequest.class)
                                    )
                            ),
                            responses = {
                                    @ApiResponse(responseCode = "200", description = "Authentication successful",
                                            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                                    schema = @Schema(implementation = AuthenticationResponse.class))),
                                    @ApiResponse(responseCode = "400", description = "Invalid credentials"),
                                    @ApiResponse(responseCode = "409", description = "Authentication failed"),
                                    @ApiResponse(responseCode = "500", description = "Internal server error")
                            }
                    )
            ),
            @RouterOperation(
                    path = "/api/v1/users",
                    method = RequestMethod.POST,
                    operation = @Operation(
                            operationId = "createUser",
                            summary = "Create a new user",
                            description = "Creates a new user with the provided personal and professional information",
                            requestBody = @RequestBody(
                                    description = "User creation request",
                                    required = true,
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = UserCreateRequest.class)
                                    )
                            ),
                            responses = {
                                    @ApiResponse(responseCode = "201", description = "User created successfully",
                                            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                                    schema = @Schema(implementation = UserResponse.class))),
                                    @ApiResponse(responseCode = "400", description = "Invalid input data"),
                                    @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
                                    @ApiResponse(responseCode = "409", description = "Email already exists"),
                                    @ApiResponse(responseCode = "500", description = "Internal server error")
                            }
                    )
            ),
            @RouterOperation(
                    path = "/api/v1/users",
                    method = RequestMethod.GET,
                    operation = @Operation(
                            operationId = "getAllUsers",
                            summary = "Get all users",
                            description = "Retrieves a list of all registered users",
                            responses = {
                                    @ApiResponse(responseCode = "200", description = "Users retrieved successfully",
                                            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                                    schema = @Schema(implementation = UserResponse[].class))),
                                    @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
                                    @ApiResponse(responseCode = "500", description = "Internal server error")
                            }
                    )
            ),
            @RouterOperation(
                    path = "/api/v1/authorize",
                    method = RequestMethod.POST,
                    operation = @Operation(
                            operationId = "authorize",
                            summary = "Authorize resource access",
                            description = "Validates user token and authorizes access to specific resource and action",
                            requestBody = @RequestBody(
                                    description = "Authorization request",
                                    required = true,
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = AuthorizationRequest.class)
                                    )
                            ),
                            responses = {
                                    @ApiResponse(responseCode = "200", description = "Authorization result",
                                            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                                    schema = @Schema(implementation = AuthorizationResponse.class))),
                                    @ApiResponse(responseCode = "400", description = "Invalid request"),
                                    @ApiResponse(responseCode = "500", description = "Internal server error")
                            }
                    )
            )
    })
    public RouterFunction<ServerResponse> routerFunction(Handler handler) {
        return route(POST(routePaths.getLogin()), authenticationHandler::login)
                .andRoute(POST(routePaths.getUsers()), userHandler::listenSaveUser)
                .andRoute(GET(routePaths.getUsers()), userHandler::listenGetAllUsers)
                .andRoute(POST(routePaths.getAuthorize()), authenticationHandler::authorize);
    }
}
