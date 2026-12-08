class ExtractMethodTest {
private final int value;

public ExtractMethodTest(int value) {
    this.value = value;
}

public synchronized int calculate() {
    int result;
    return newMethod();
}

private int newMethod() {
    int result;
    // extract method
    switch (value) {
        case 1:
            result = value * 2;
            break;
        case 2:
            result = value * 3;
            break;
        default:
            result = value * 4;
            break;
    }
    return result;
    // end
}

}
