package com.example.server.global.exception;

import com.example.server.global.exception.model.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.context.request.ServletWebRequest;

import com.example.server.global.exception.dto.ErrorResponse;
import com.example.server.global.exception.message.ErrorMessage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.sql.SQLIntegrityConstraintViolationException;


@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(BadRequestException.class)
	public ResponseEntity<ErrorResponse> handleBadRequestException(final BadRequestException e) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
			.body(ErrorResponse.of(e.getErrorMessage()));
	}

	@ExceptionHandler(UnauthorizedException.class)
	public ResponseEntity<ErrorResponse> handleUnauthorizedException(final UnauthorizedException e) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
			.body(ErrorResponse.of(e.getErrorMessage()));
	}

	@ExceptionHandler(ForbiddenException.class)
	public ResponseEntity<ErrorResponse> handleForbiddenException(final ForbiddenException e) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
			.body(ErrorResponse.of(e.getErrorMessage()));
	}

	@ExceptionHandler(NotFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFoundException(final NotFoundException e) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
			.body(ErrorResponse.of(e.getErrorMessage()));
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ErrorResponse> handleConflictException(final ConflictException e) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
			.body(ErrorResponse.of(e.getErrorMessage()));
	}

	@ExceptionHandler(NeurousException.class)
	public ResponseEntity<ErrorResponse> handleNeurous(NeurousException e, HttpServletRequest req) {

		log.warn("[NeurousException] {} {} -> code={}, message={}",
				req.getMethod(), req.getRequestURI(),
				e.getErrorMessage().getCode(),
				e.getMessage()
		);

		return ResponseEntity
				.status(e.getErrorMessage().getStatus())
				.body(ErrorResponse.of(
						e.getErrorMessage().getStatus(),
						e.getErrorMessage().getCode(),
						e.getMessage()
				));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpectedException(Exception e, HttpServletRequest req) {

		log.error("[UnhandledException] {} {}", req.getMethod(), req.getRequestURI(), e);

		return ResponseEntity
				.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(ErrorResponse.of(ErrorMessage.INTERNAL_SERVER_ERROR));
	}

	@Override
	protected ResponseEntity<Object> handleExceptionInternal(
			Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {

		ErrorMessage errorMessage = switch (ex) {
			case MethodArgumentNotValidException e -> ErrorMessage.NS_VALIDATION_FAILED;
			case HandlerMethodValidationException e -> ErrorMessage.NS_VALIDATION_FAILED;
			case MissingServletRequestParameterException e -> ErrorMessage.NS_VALIDATION_NULL_OR_BLANK;
			case HttpMessageNotReadableException e -> ErrorMessage.NS_ENUM_VALUE_BAD_REQUEST;
			case TypeMismatchException e -> ErrorMessage.NS_ENUM_VALUE_BAD_REQUEST;
			case HttpRequestMethodNotSupportedException e -> ErrorMessage.NS_METHOD_NOT_ALLOWED;
			case HttpMediaTypeNotSupportedException e -> ErrorMessage.NS_UNSUPPORTED_MEDIA_TYPE;
			case NoResourceFoundException e -> ErrorMessage.NS_API_NOT_FOUND;
			default -> statusCode.is4xxClientError()
					? ErrorMessage.NS_INVALID_REQUEST : ErrorMessage.INTERNAL_SERVER_ERROR;
		};

		// ① status는 enum 값이 아니라 Spring이 판단한 statusCode를 그대로 → 헤더/바디 불일치 방지
		ErrorResponse errorBody = ErrorResponse.of(
				statusCode.value(), errorMessage.getCode(), resolveMessage(ex, errorMessage));

		// ② 원인은 로그에만 남김 (응답에 ex.getMessage()를 넣으면 Jackson 내부 정보가 노출됨)
		HttpServletRequest req = ((ServletWebRequest) request).getRequest();
		if (statusCode.is5xxServerError()) {
			log.error("[{}] {} {}", errorMessage.getCode(), req.getMethod(), req.getRequestURI(), ex);
		} else {
			log.warn("[{}] {} {} -> {}", errorMessage.getCode(), req.getMethod(), req.getRequestURI(), ex.getMessage());
		}

		// ③ headers를 그대로 넘겨야 405의 Allow, 415의 Accept 헤더가 유지됨
		return super.handleExceptionInternal(ex, errorBody, headers, statusCode, request);
	}

	private String resolveMessage(Exception ex, ErrorMessage errorMessage) {
		if (ex instanceof MethodArgumentNotValidException e && e.getBindingResult().hasFieldErrors()) {
			return e.getBindingResult().getFieldErrors().get(0).getDefaultMessage();
		}
		if (ex instanceof HandlerMethodValidationException e && !e.getAllErrors().isEmpty()) {
			return e.getAllErrors().get(0).getDefaultMessage();
		}
		if (ex instanceof MissingServletRequestParameterException e) {
			return errorMessage.getMessage() + " (" + e.getParameterName() + ")";
		}
		return errorMessage.getMessage();
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException e, HttpServletRequest req) {
		log.warn("[AUTH1003] {} {} -> {}", req.getMethod(), req.getRequestURI(), e.getMessage());
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ErrorResponse.of(ErrorMessage.ACCESS_DENIED));
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(
			DataIntegrityViolationException e, HttpServletRequest req) {

		if (e.getMostSpecificCause() instanceof SQLIntegrityConstraintViolationException sqlEx
				&& sqlEx.getErrorCode() == 1062) {
			log.warn("[DuplicateKey] {} {}", req.getMethod(), req.getRequestURI());
			return ResponseEntity.status(HttpStatus.CONFLICT)
					.body(ErrorResponse.of(ErrorMessage.NS_DUPLICATE_REQUEST));
		}
		log.error("[DataIntegrityViolation] {} {}", req.getMethod(), req.getRequestURI(), e);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(ErrorResponse.of(ErrorMessage.INTERNAL_SERVER_ERROR));
	}
}
