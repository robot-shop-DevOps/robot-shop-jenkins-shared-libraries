import org.robot.shop.HelperFunctions

def call(Map docker) {
    gitCommit = docker.gitCommit
    imageName = docker.imageName
    ecrUrl    = docker.ecrUrl
    def imageTag

    stage('Generate docker image tag') {
        imageTag = HelperFunctions.generateImageTag(docker.gitCommit)
        env.image_tag = imageTag
    }

    stage('Build docker image') {
        sh HelperFunctions.buildImage([
            imageName: imageName,
            imageTag : imageTag,
            ecrUrl   : ecrUrl
        ])
    }

    stage('Push docker image') {
        sh HelperFunctions.pushImage([
            imageName: imageName,
            imageTag : env.image_,
            ecrUrl   : ecrUrl
        ])
    }
}