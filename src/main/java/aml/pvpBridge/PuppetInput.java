package aml.pvpBridge;

public record PuppetInput(
        boolean forward,
        boolean backward,
        boolean left,
        boolean right,
        boolean jump,
        boolean shift,
        boolean sprint,
        float deltaYaw,
        float deltaPitch,
        boolean attack
) {
    public PuppetInput() {
        this(false, false, false, false, false, false, false, 0.0f, 0.0f, false);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private boolean forward = false;
        private boolean backward = false;
        private boolean left = false;
        private boolean right = false;
        private boolean jump = false;
        private boolean shift = false;
        private boolean sprint = false;
        private float yawDelta = 0.0f;
        private float pitchDelta = 0.0f;
        private boolean attack = false;

        public Builder forward(boolean val) { this.forward = val; return this; }
        public Builder backward(boolean val) { this.backward = val; return this; }
        public Builder left(boolean val) { this.left = val; return this; }
        public Builder right(boolean val) { this.right = val; return this; }
        public Builder jump(boolean val) { this.jump = val; return this; }
        public Builder shift(boolean val) { this.shift = val; return this; }
        public Builder sprint(boolean val) { this.sprint = val; return this; }
        public Builder yawDelta(float val) { this.yawDelta = val; return this; }
        public Builder pitchDelta(float val) { this.pitchDelta = val; return this; }
        public Builder attack(boolean val) { this.attack = val; return this; }

        public PuppetInput build() {
            return new PuppetInput(forward, backward, left, right, jump, shift, sprint, yawDelta, pitchDelta, attack);
        }
    }
}
