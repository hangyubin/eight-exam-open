<template>
  <div>
    <svg-icon icon-class="github" @click="goto" />
  </div>
</template>

<script>
export default {
  name: 'gitee',
  data() {
    return {
      url: 'https://gitee.com/chinaiotcenter/eight-exam-open'
    }
  },
  methods: {
    goto() {
      window.open(this.url)
    }
  }
}
</script>