package ru.hh.school.unittesting.homework;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LibraryManagerTest {

    @Mock
    private UserService userService;
    @Mock
    private NotificationService notificationService;
    @InjectMocks
    private LibraryManager libraryManager;

    @BeforeEach
    void setUp() {
        libraryManager.addBook("Book1", 1);
    }

    @Test
    void testGetAvailableCopiesBookNotExist() {
        int availableCopies = libraryManager.getAvailableCopies("Book2");

        assertEquals(0, availableCopies);
    }

    @Test
    void testGetAvailableCopiesBookExist() {
        int availableCopies = libraryManager.getAvailableCopies("Book1");

        assertEquals(1, availableCopies);
    }

    @Test
    void testAddBookNormalQuantity() {
        int curBookCount = libraryManager.getAvailableCopies("Book1");
        assertEquals(1, curBookCount);

        libraryManager.addBook("Book1", 4);
        curBookCount = libraryManager.getAvailableCopies("Book1");

        assertEquals(5, curBookCount);
    }

    @Test
    void testBorrowBookByInactiveUser() {
        when(userService.isUserActive("User1")).thenReturn(false);

        int bookCountBeforeBorrow = libraryManager.getAvailableCopies("Book1");
        boolean borrowResult = libraryManager.borrowBook("Book1", "User1");
        int bookCountAfterBorrow = libraryManager.getAvailableCopies("Book1");

        assertFalse(borrowResult);
        assertEquals(bookCountBeforeBorrow, bookCountAfterBorrow);
        verify(notificationService, times(1))
                .notifyUser("User1", "Your account is not active.");
    }

    @Test
    void testBorrowBookWithoutBooks() {
        when(userService.isUserActive("User1")).thenReturn(true);


        int bookCountBeforeBorrow = libraryManager.getAvailableCopies("Book2");
        boolean borrowResult = libraryManager.borrowBook("Book2", "User1");
        int bookCountAfterBorrow = libraryManager.getAvailableCopies("Book2");

        assertFalse(borrowResult);
        assertEquals(bookCountBeforeBorrow, bookCountAfterBorrow);
    }

    @Test
    void testBorrowBookActiveUserNormalBooksCount() {
        when(userService.isUserActive("User1")).thenReturn(true);

        int bookCountBeforeBorrow = libraryManager.getAvailableCopies("Book1");
        boolean borrowResult = libraryManager.borrowBook("Book1", "User1");
        int bookCountAfterBorrow = libraryManager.getAvailableCopies("Book1");

        assertTrue(borrowResult);
        assertEquals(bookCountBeforeBorrow, bookCountAfterBorrow + 1);
        verify(notificationService, times(1))
                .notifyUser("User1", "You have borrowed the book: Book1");
    }

    @Test
    void testReturnBookWhenBookNotBorrowed() {
        int bookCountBeforeReturn = libraryManager.getAvailableCopies("Book1");
        boolean returnResult = libraryManager.returnBook("Book1", "User1");
        int bookCountAfterReturn = libraryManager.getAvailableCopies("Book1");

        assertFalse(returnResult);
        assertEquals(bookCountBeforeReturn, bookCountAfterReturn);
    }

    @Test
    void testReturnBookIncorrectUser() {
        when(userService.isUserActive("User1")).thenReturn(true);

        libraryManager.borrowBook("Book1", "User1");

        int bookCountBeforeReturn = libraryManager.getAvailableCopies("Book1");
        boolean returnResult = libraryManager.returnBook("Book1", "User2");
        int bookCountAfterReturn = libraryManager.getAvailableCopies("Book1");

        assertFalse(returnResult);
        assertEquals(bookCountBeforeReturn, bookCountAfterReturn);
    }

    @Test
    void testReturnBookIncorrectUserAndBookNotBorrowed() {
        when(userService.isUserActive("User1")).thenReturn(true);

        libraryManager.borrowBook("Book1", "User1");

        int bookCountBeforeReturn = libraryManager.getAvailableCopies("Book1");
        boolean returnResult = libraryManager.returnBook("Book2", "User2");
        int bookCountAfterReturn = libraryManager.getAvailableCopies("Book1");

        assertFalse(returnResult);
        assertEquals(bookCountBeforeReturn, bookCountAfterReturn);
    }

    @Test
    void testReturnBookCorrectUserAndBookIsBorrowed() {
        when(userService.isUserActive("User1")).thenReturn(true);

        libraryManager.borrowBook("Book1", "User1");

        int bookCountBeforeReturn = libraryManager.getAvailableCopies("Book1");
        boolean returnResult = libraryManager.returnBook("Book1", "User1");
        int bookCountAfterReturn = libraryManager.getAvailableCopies("Book1");

        assertTrue(returnResult);
        assertEquals(bookCountBeforeReturn, bookCountAfterReturn - 1);
        verify(notificationService, times(1))
                .notifyUser("User1", "You have returned the book: Book1");
    }

    @ParameterizedTest
    @CsvSource({
            "-1, false, false",
            "-1, true, false",
            "-1, false, true",
            "-1, true, true"
    })
    void testCalculateDynamicLateFeeNegativeOverdueDays(
            int overdueDays,
            boolean isBestseller,
            boolean isPremiumMember
    ) {
        var exception = assertThrows(
                IllegalArgumentException.class,
                () -> libraryManager.calculateDynamicLateFee(overdueDays, isBestseller, isPremiumMember)
        );

        assertEquals("Overdue days cannot be negative.", exception.getMessage());
    }

    @ParameterizedTest
    @CsvSource({
        "0, false, false",
        "0, true, false",
        "0, false, true",
        "0, true, true"
    })
    void testCalculateDynamicLateFeeWithoutOverdue(
            int overdueDays,
            boolean isBestseller,
            boolean isPremiumMember
    ) {
        double calculatedFee = libraryManager.calculateDynamicLateFee(overdueDays, isBestseller, isPremiumMember);

        assertEquals(0.0, calculatedFee);
    }

    @ParameterizedTest
    @CsvSource({
            "2, false, false, 1.0",
            "2, true, false, 1.5",
            "2, false, true, 0.8",
            "2, true, true, 1.2"
    })
    void testCalculateDynamicLateFeeWithNormalOverdue(
            int overdueDays,
            boolean isBestseller,
            boolean isPremiumMember,
            double expectedFee
    ) {
        double calculatedFee = libraryManager.calculateDynamicLateFee(overdueDays, isBestseller, isPremiumMember);

        assertEquals(expectedFee, calculatedFee);
    }
}
