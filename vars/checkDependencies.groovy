import org.robot.shop.HelperFunctions

def call() {
    parallel (
        "Helm": {
            sh HelperFunctions.helmCheck()
        },
        
        "AWS CLI": {
            sh HelperFunctions.awsCliCheck()
        },

        "Docker": {
            sh HelperFunctions.dockerCheck()
        },

        "Kind": {
            sh HelperFunctions.kindCheck()
        }
    )
}