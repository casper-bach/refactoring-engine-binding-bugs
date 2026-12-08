class OriginalClass {
        private boolean flag = false;

    public void callerMethod() throws InterruptedException {
        flag = true;
        notify();
    }
}
